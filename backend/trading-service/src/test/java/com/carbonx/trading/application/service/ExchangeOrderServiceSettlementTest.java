package com.carbonx.trading.application.service;

import com.carbonx.common.outbox.OutboxPort;
import com.carbonx.trading.application.port.out.ExchangeCandleRepositoryPort;
import com.carbonx.trading.application.port.out.ExchangeOrderRepositoryPort;
import com.carbonx.trading.application.port.out.ExchangeTradeRepositoryPort;
import com.carbonx.trading.domain.exchange.ExchangeOrder;
import com.carbonx.trading.domain.exchange.ExchangeOrderStatus;
import com.carbonx.trading.domain.exchange.ExchangeSide;
import com.carbonx.trading.domain.exchange.PriceTimeMatchingEngine;
import com.carbonx.trading.infrastructure.client.LedgerServiceClient;
import com.carbonx.trading.infrastructure.client.RegistryServiceClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExchangeOrderServiceSettlementTest {

    @Mock private ExchangeOrderRepositoryPort orders;
    @Mock private ExchangeTradeRepositoryPort trades;
    @Mock private ExchangeCandleRepositoryPort candles;
    @Mock private LedgerServiceClient ledgerClient;
    @Mock private RegistryServiceClient registryClient;
    @Mock private OutboxPort outbox;

    @Test
    void buyerIsChargedOnceHoldReleasedBeforeSettlement() {
        var service = new ExchangeOrderService(orders, trades, candles, new PriceTimeMatchingEngine(),
                ledgerClient, registryClient, outbox);
        Instant now = Instant.now();
        var ask = new ExchangeOrder(2L, 20L, 20L, null, ExchangeSide.SELL,
                com.carbonx.trading.domain.exchange.ExchangeOrderType.LIMIT,
                new BigDecimal("9.5000"), null, 10L, 0L, ExchangeOrderStatus.OPEN, now);

        when(orders.findByIdempotencyKey("buy-key")).thenReturn(Optional.empty());
        when(orders.findLiveAsks()).thenReturn(List.of(ask));
        when(orders.save(any(), any(), any(), any(), any())).thenAnswer(inv -> {
            ExchangeOrder o = inv.getArgument(0);
            return o.id() == null ? o.withId(1L) : o;
        });
        when(orders.findById(2L)).thenReturn(Optional.of(ask));

        service.place(10L, 10L, ExchangeSide.BUY,
                com.carbonx.trading.domain.exchange.ExchangeOrderType.LIMIT,
                new BigDecimal("9.5000"), 10L, null, "buy-key");

        verify(ledgerClient, times(1)).holdForExchange(any());
        verify(ledgerClient, times(1)).releaseExchangeHold(any());
        verify(ledgerClient, times(1)).settleOrderPayment(any(), any());
        verify(outbox, times(1)).append(any());
        verify(registryClient, never()).transferCredits(any(), any());
    }

    @Test
    void marketOrderWithPartialLiquidityIsRejectedAndRemainderReleased() {
        var service = new ExchangeOrderService(orders, trades, candles, new PriceTimeMatchingEngine(),
                ledgerClient, registryClient, outbox);
        Instant now = Instant.now();
        var ask = new ExchangeOrder(2L, 20L, 20L, null, ExchangeSide.SELL,
                com.carbonx.trading.domain.exchange.ExchangeOrderType.LIMIT,
                new BigDecimal("9.5000"), null, 5L, 0L, ExchangeOrderStatus.OPEN, now);

        when(orders.findByIdempotencyKey("market-key")).thenReturn(Optional.empty());
        when(orders.findLiveAsks()).thenReturn(List.of(ask));
        when(orders.save(any(), any(), any(), any(), any())).thenAnswer(inv -> {
            ExchangeOrder o = inv.getArgument(0);
            return o.id() == null ? o.withId(3L) : o;
        });
        when(orders.findById(2L)).thenReturn(Optional.of(ask));

        var result = service.place(10L, 10L, ExchangeSide.BUY,
                com.carbonx.trading.domain.exchange.ExchangeOrderType.MARKET,
                null, 10L, null, "market-key");

        assertThat(result.status()).isEqualTo(ExchangeOrderStatus.REJECTED);
        assertThat(result.fills()).hasSize(1);
        // 1 release for the filled part (before settlement) + 1 for the unfilled remainder.
        verify(ledgerClient, times(2)).releaseExchangeHold(any());
    }

    @Test
    void registryTransferFailureRefundsLedgerBeforeRethrowing() {
        var service = new ExchangeOrderService(orders, trades, candles, new PriceTimeMatchingEngine(),
                ledgerClient, registryClient, outbox);
        Instant now = Instant.now();
        var ask = new ExchangeOrder(2L, 20L, 20L, 9L, ExchangeSide.SELL,
                com.carbonx.trading.domain.exchange.ExchangeOrderType.LIMIT,
                new BigDecimal("9.5000"), null, 10L, 0L, ExchangeOrderStatus.OPEN, now);

        when(orders.findByIdempotencyKey("sell-key")).thenReturn(Optional.empty());
        when(orders.findLiveAsks()).thenReturn(List.of(ask));
        when(orders.save(any(), any(), any(), any(), any())).thenAnswer(inv -> {
            ExchangeOrder o = inv.getArgument(0);
            return o.id() == null ? o.withId(5L) : o;
        });
        when(orders.findById(2L)).thenReturn(Optional.of(ask));
        org.mockito.Mockito.doThrow(new RuntimeException("registry down"))
                .when(registryClient).transferCredits(any(), any());

        try {
            service.place(10L, 10L, ExchangeSide.BUY,
                    com.carbonx.trading.domain.exchange.ExchangeOrderType.LIMIT,
                    new BigDecimal("9.5000"), 10L, null, "sell-key");
            throw new AssertionError("expected transfer failure");
        } catch (RuntimeException expected) {
            verify(ledgerClient, times(1)).refundOrderPayment(any(), any());
        }
    }
}
