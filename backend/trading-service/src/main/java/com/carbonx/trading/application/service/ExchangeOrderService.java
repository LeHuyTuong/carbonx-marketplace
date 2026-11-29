package com.carbonx.trading.application.service;

import com.carbonx.common.events.IntegrationEvents.OrderSettledEvent;
import com.carbonx.common.outbox.OutboxPort;
import com.carbonx.trading.application.exception.TradingApplicationException;
import com.carbonx.trading.application.port.in.ExchangeCommandUseCase;
import com.carbonx.trading.application.port.in.ExchangeQueryUseCase;
import com.carbonx.trading.application.port.out.ExchangeCandleRepositoryPort;
import com.carbonx.trading.application.port.out.ExchangeCandleRepositoryPort.CandleView;
import com.carbonx.trading.application.port.out.ExchangeOrderRepositoryPort;
import com.carbonx.trading.application.port.out.ExchangeTradeRepositoryPort;
import com.carbonx.trading.domain.exchange.ExchangeOrder;
import com.carbonx.trading.domain.exchange.ExchangeOrderStatus;
import com.carbonx.trading.domain.exchange.ExchangeOrderType;
import com.carbonx.trading.domain.exchange.ExchangeSide;
import com.carbonx.trading.domain.exchange.PriceTimeMatchingEngine;
import com.carbonx.trading.domain.exchange.TradeProposal;
import com.carbonx.trading.domain.shared.DomainValidationException;
import com.carbonx.trading.infrastructure.client.LedgerServiceClient;
import com.carbonx.trading.infrastructure.client.RegistryServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Application service for the real exchange: validates, holds assets, matches, settles, records. */
@Service
@Transactional
@Slf4j
@RequiredArgsConstructor
public class ExchangeOrderService implements ExchangeCommandUseCase, ExchangeQueryUseCase {

    static final String MARKET = "VM0038-USD";
    static final BigDecimal MARKET_BUFFER = new BigDecimal("1.02");

    private record TransferRecord(Long sellerHoldingId, Long buyerCompanyId, long quantity,
                                  long serialStart, String key) {
    }

    private final ExchangeOrderRepositoryPort orderRepository;
    private final ExchangeTradeRepositoryPort tradeRepository;
    private final ExchangeCandleRepositoryPort candleRepository;
    private final PriceTimeMatchingEngine matchingEngine;
    private final LedgerServiceClient ledgerClient;
    private final RegistryServiceClient registryClient;
    private final OutboxPort outbox;

    @Override
    public PlaceOrderResult place(Long companyId, Long userId, ExchangeSide side, ExchangeOrderType type,
                                  BigDecimal price, long quantity, Long holdingId, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw TradingApplicationException.badRequest("Idempotency-Key is required");
        }
        var existing = orderRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return new PlaceOrderResult(existing.get().id(), existing.get().status(), List.of());
        }
        if (companyId == null || userId == null || side == null || type == null || quantity <= 0) {
            throw TradingApplicationException.badRequest("companyId, userId, side, type and positive quantity are required");
        }
        if (type == ExchangeOrderType.LIMIT && (price == null || price.signum() <= 0)) {
            throw TradingApplicationException.badRequest("LIMIT orders require a positive price");
        }

        BigDecimal holdAmount = null;
        if (side == ExchangeSide.BUY) {
            BigDecimal settlementPrice = type == ExchangeOrderType.LIMIT
                    ? price
                    : bestAskPrice().map(p -> p.multiply(MARKET_BUFFER).setScale(4, RoundingMode.HALF_UP))
                    .orElseThrow(() -> TradingApplicationException.badRequest("No liquidity for MARKET buy"));
            holdAmount = settlementPrice.multiply(BigDecimal.valueOf(quantity)).setScale(4, RoundingMode.HALF_UP);
            ledgerClient.holdForExchange(new LedgerServiceClient.HoldRequest(
                    idempotencyKey + ":hold", userId, holdAmount, idempotencyKey));
        } else {
            if (holdingId == null) {
                throw TradingApplicationException.badRequest("holdingId is required for SELL orders");
            }
            registryClient.lockCredits(holdingId, new RegistryServiceClient.LockRequest(
                    idempotencyKey + ":lock", companyId, quantity, idempotencyKey));
        }

        Instant now = Instant.now();
        ExchangeOrder taker = createOrder(companyId, userId, side, type, price, holdAmount,
                quantity, holdingId, now);
        String orderCode = "EX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        taker = orderRepository.save(taker, orderCode, idempotencyKey, userId, idempotencyKey);

        List<ExchangeOrder> makers = side == ExchangeSide.BUY
                ? orderRepository.findLiveAsks()
                : orderRepository.findLiveBids();
        List<TradeProposal> fills = matchingEngine.match(taker, makers);
        BigDecimal[] releasedHold = {BigDecimal.ZERO};
        java.util.List<TransferRecord> transfers = new java.util.ArrayList<>();
        try {
            for (int i = 0; i < fills.size(); i++) {
                TradeProposal fill = fills.get(i);
                ExchangeOrder maker = orderRepository.findById(makerId(fill, side))
                        .orElseThrow(() -> TradingApplicationException.notFound("Matching order disappeared"));
                releasedHold[0] = releasedHold[0].add(
                        settleFill(taker, maker, fill, idempotencyKey + ":fill:" + i, transfers));
                taker = taker.withFill(fill.quantity());
                maker = maker.withFill(fill.quantity());
                orderRepository.save(taker, orderCode, idempotencyKey, userId, idempotencyKey);
                orderRepository.save(maker, "EX-" + maker.id(), idempotencyKey,
                        maker.userId(), idempotencyKey);
                tradeRepository.save(fill);
                recordCandle(fill, now);
            }
        } catch (RuntimeException failure) {
            reverseCompletedTransfers(transfers);
            compensateUnfilledHold(taker, side, userId, holdAmount, releasedHold[0], idempotencyKey);
            throw failure;
        }
        ExchangeOrder result = taker;
        if (taker.type() == ExchangeOrderType.MARKET && taker.remainingQuantity() > 0) {
            BigDecimal remainingAmount = holdAmount == null ? BigDecimal.ZERO
                    : holdAmount.multiply(BigDecimal.valueOf(taker.remainingQuantity()))
                            .divide(BigDecimal.valueOf(taker.quantity()), 4, RoundingMode.HALF_UP);
            if (side == ExchangeSide.BUY && remainingAmount.signum() > 0) {
                ledgerClient.releaseExchangeHold(new LedgerServiceClient.HoldRequest(
                        idempotencyKey + ":market-release", userId, remainingAmount, idempotencyKey));
            } else if (side == ExchangeSide.SELL && taker.holdingId() != null) {
                registryClient.releaseCredits(taker.holdingId(),
                        new RegistryServiceClient.ReleaseRequest(
                                idempotencyKey + ":market-release", taker.remainingQuantity(),
                                "MARKET order had no full liquidity"));
            }
            result = orderRepository.save(taker.rejected(), orderCode, idempotencyKey, userId, idempotencyKey);
        }
        return new PlaceOrderResult(result.id(), result.status(), fills);
    }

    @Override
    public void cancel(Long companyId, Long orderId) {
        ExchangeOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> TradingApplicationException.notFound("Exchange order not found: " + orderId));
        if (!order.companyId().equals(companyId)) {
            throw TradingApplicationException.forbidden("Cannot cancel another company's exchange order");
        }
        if (!order.isLive()) {
            throw TradingApplicationException.conflict("Only OPEN or PARTIAL orders can be cancelled");
        }
        if (order.side() == ExchangeSide.BUY) {
            BigDecimal remaining = order.holdAmount() == null ? BigDecimal.ZERO
                    : order.holdAmount().multiply(BigDecimal.valueOf(order.remainingQuantity()))
                            .divide(BigDecimal.valueOf(order.quantity()), 4, RoundingMode.HALF_UP);
            if (remaining.signum() > 0) {
                ledgerClient.releaseExchangeHold(new LedgerServiceClient.HoldRequest(
                        "release-" + order.id(), order.userId(), remaining, String.valueOf(order.id())));
            }
        } else if (order.holdingId() != null) {
            registryClient.releaseCredits(order.holdingId(), new RegistryServiceClient.ReleaseRequest(
                    "release-" + order.id(), order.remainingQuantity(), "exchange order cancelled"));
        }
        orderRepository.save(order.cancelled(), "EX-" + order.id(), "cancel-" + order.id(),
                order.userId(), idempotencyForCancellation(order));
    }

    @Override
    public OrderBookView orderBook(int depth) {
        int size = depth <= 0 ? 20 : Math.min(depth, 100);
        return new OrderBookView(
                aggregate(orderRepository.findLiveBids(), true, size),
                aggregate(orderRepository.findLiveAsks(), false, size));
    }

    @Override
    public List<CandleView> candles(String market, String interval, Instant from, int limit) {
        String resolvedInterval = interval == null || interval.isBlank() ? "5m" : interval;
        return candleRepository.find(market == null ? MARKET : market, resolvedInterval,
                from == null ? Instant.EPOCH : from, Math.min(Math.max(limit, 1), 200));
    }

    @Override
    public List<TradeProposal> trades(int limit) {
        return tradeRepository.findRecent(Math.min(Math.max(limit, 1), 50));
    }

    @Override
    public List<ExchangeOrder> myOrders(Long companyId) {
        return orderRepository.findByCompanyId(companyId);
    }

    private BigDecimal settleFill(ExchangeOrder taker, ExchangeOrder maker, TradeProposal fill, String fillKey,
                                  java.util.List<TransferRecord> transfers) {
        Long buyerId = taker.side() == ExchangeSide.BUY ? taker.userId() : maker.userId();
        Long sellerId = taker.side() == ExchangeSide.SELL ? taker.userId() : maker.userId();
        BigDecimal gross = fill.price().multiply(BigDecimal.valueOf(fill.quantity()))
                .setScale(4, RoundingMode.HALF_UP);
        // The BUY side was debited at placement; release that hold before settling so the buyer
        // is charged exactly once for this fill.
        ExchangeOrder buyer = taker.side() == ExchangeSide.BUY ? taker : maker;
        BigDecimal released = BigDecimal.ZERO;
        if (buyer.holdAmount() != null && buyer.holdAmount().signum() > 0) {
            released = buyer.holdAmount()
                    .multiply(BigDecimal.valueOf(fill.quantity()))
                    .divide(BigDecimal.valueOf(buyer.quantity()), 4, RoundingMode.HALF_UP);
            ledgerClient.releaseExchangeHold(new LedgerServiceClient.HoldRequest(
                    fillKey + ":release", buyer.userId(), released, String.valueOf(buyer.id())));
        }
        ledgerClient.settleOrderPayment(fill.buyOrderId(),
                new LedgerServiceClient.SettlePaymentRequest(
                        fillKey, buyerId, sellerId, gross, BigDecimal.ZERO));

        ExchangeOrder seller = taker.side() == ExchangeSide.SELL ? taker : maker;
        try {
            if (seller.holdingId() != null) {
                Long buyerCompanyId = taker.side() == ExchangeSide.BUY ? taker.companyId() : maker.companyId();
                var transferred = registryClient.transferCredits(seller.holdingId(),
                        new RegistryServiceClient.TransferRequest(
                                fillKey, buyerCompanyId, fill.quantity(), String.valueOf(fill.buyOrderId())));
                transfers.add(new TransferRecord(seller.holdingId(), buyerCompanyId, fill.quantity(),
                        transferred == null ? seller.id() : transferred.serialStart(), fillKey));
            }
        } catch (RuntimeException transferFailure) {
            // Money already moved; reverse it before the local transaction rolls back.
            ledgerClient.refundOrderPayment(fill.buyOrderId(),
                    new LedgerServiceClient.RefundPaymentRequest(
                            fillKey + ":refund", "registry transfer failed"));
            throw transferFailure;
        }
        outbox.append(new OrderSettledEvent(fill.buyOrderId(), "EXCHANGE-" + fillKey,
                null, null, taker.companyId(), maker.companyId(), fill.quantity(),
                gross, BigDecimal.ZERO));
        return released;
    }

    private void reverseCompletedTransfers(java.util.List<TransferRecord> transfers) {
        for (TransferRecord transfer : transfers) {
            try {
                registryClient.reverseTransfer(transfer.sellerHoldingId(),
                        new RegistryServiceClient.ReverseTransferRequest(
                                transfer.key() + ":reverse", transfer.buyerCompanyId(),
                                transfer.quantity(), transfer.serialStart()));
            } catch (RuntimeException reversalFailure) {
                log.warn("Could not reverse exchange transfer {} — manual reconciliation required",
                        transfer.key(), reversalFailure);
            }
        }
    }

    private void compensateUnfilledHold(ExchangeOrder taker, ExchangeSide side, Long userId,
                                        BigDecimal holdAmount, BigDecimal releasedHold, String idempotencyKey) {
        if (side == ExchangeSide.BUY) {
            BigDecimal remaining = holdAmount == null ? BigDecimal.ZERO : holdAmount.subtract(releasedHold);
            if (remaining.signum() > 0) {
                ledgerClient.releaseExchangeHold(new LedgerServiceClient.HoldRequest(
                        idempotencyKey + ":rollback", userId, remaining, idempotencyKey));
            }
        } else if (taker.holdingId() != null && taker.remainingQuantity() > 0) {
            registryClient.releaseCredits(taker.holdingId(),
                    new RegistryServiceClient.ReleaseRequest(
                            idempotencyKey + ":rollback", taker.remainingQuantity(), "exchange order rolled back"));
        }
    }

    private void recordCandle(TradeProposal fill, Instant at) {
        for (String interval : List.of("1m", "5m", "1h")) {
            candleRepository.upsert(MARKET, interval, bucket(at, interval), fill.price(), fill.quantity());
        }
    }

    private static Instant bucket(Instant at, String interval) {
        return switch (interval) {
            case "5m" -> Instant.ofEpochSecond(at.getEpochSecond() / 300 * 300);
            case "1h" -> Instant.ofEpochSecond(at.getEpochSecond() / 3600 * 3600);
            default -> at.truncatedTo(ChronoUnit.MINUTES);
        };
    }

    private static Long makerId(TradeProposal fill, ExchangeSide takerSide) {
        return takerSide == ExchangeSide.BUY ? fill.sellOrderId() : fill.buyOrderId();
    }

    private static ExchangeOrder createOrder(Long companyId, Long userId, ExchangeSide side,
                                              ExchangeOrderType type, BigDecimal price, BigDecimal holdAmount,
                                              long quantity, Long holdingId, Instant now) {
        if (side == ExchangeSide.BUY) {
            return type == ExchangeOrderType.LIMIT
                    ? ExchangeOrder.limit(companyId, userId, side, price, quantity, now)
                    : ExchangeOrder.marketWithHold(companyId, userId, side, holdAmount, quantity, now);
        }
        return type == ExchangeOrderType.LIMIT
                ? new ExchangeOrder(null, companyId, userId, holdingId, side, type, price,
                        null, quantity, 0L, ExchangeOrderStatus.OPEN, now)
                : new ExchangeOrder(null, companyId, userId, holdingId, side, type, null,
                        null, quantity, 0L, ExchangeOrderStatus.OPEN, now);
    }

    private java.util.Optional<BigDecimal> bestAskPrice() {
        return orderRepository.findLiveAsks().stream().findFirst().map(ExchangeOrder::price);
    }

    private static List<Level> aggregate(List<ExchangeOrder> orders, boolean descending, int size) {
        Map<BigDecimal, Long> grouped = orders.stream()
                .collect(Collectors.groupingBy(ExchangeOrder::price,
                        Collectors.summingLong(ExchangeOrder::remainingQuantity)));
        return grouped.entrySet().stream()
                .sorted(descending
                        ? Map.Entry.<BigDecimal, Long>comparingByKey().reversed()
                        : Map.Entry.comparingByKey())
                .limit(size)
                .map(e -> new Level(e.getKey(), e.getValue()))
                .toList();
    }

    private static String idempotencyForCancellation(ExchangeOrder order) {
        return "cancel-" + order.id() + "-" + order.status();
    }
}
