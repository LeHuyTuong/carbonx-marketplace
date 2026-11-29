package com.carbonx.trading.api;

import com.carbonx.trading.application.port.in.ExchangeCommandUseCase;
import com.carbonx.trading.application.port.in.ExchangeCommandUseCase.PlaceOrderResult;
import com.carbonx.trading.application.port.in.ExchangeQueryUseCase;
import com.carbonx.trading.application.port.out.ExchangeCandleRepositoryPort.CandleView;
import com.carbonx.trading.application.security.AuthenticatedUser;
import com.carbonx.trading.domain.exchange.ExchangeOrder;
import com.carbonx.trading.domain.exchange.ExchangeOrderStatus;
import com.carbonx.trading.domain.exchange.ExchangeOrderType;
import com.carbonx.trading.domain.exchange.ExchangeSide;
import com.carbonx.trading.domain.exchange.TradeProposal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/exchange")
@RequiredArgsConstructor
@PreAuthorize("hasRole('COMPANY')")
@Tag(name = "Exchange — order book & matching")
public class ExchangeOrderController {

    private final ExchangeCommandUseCase command;
    private final ExchangeQueryUseCase query;

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Place a LIMIT or MARKET exchange order; matching runs synchronously")
    public PlaceOrderResponse place(@AuthenticationPrincipal AuthenticatedUser principal,
                                    @RequestHeader("Idempotency-Key") String idempotencyKey,
                                    @Valid @RequestBody PlaceOrderRequest request) {
        AuthenticatedUser caller = PrincipalGuard.require(principal);
        PlaceOrderResult result = command.place(caller.effectiveCompanyId(), caller.userId(),
                request.side(), request.type(), request.price(), request.quantity(),
                request.holdingId(), idempotencyKey);
        return new PlaceOrderResponse(result.orderId(), result.status(), result.fills());
    }

    @DeleteMapping("/orders/{orderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cancel an open/partial order and release its hold")
    public void cancel(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable Long orderId) {
        command.cancel(PrincipalGuard.require(principal).effectiveCompanyId(), orderId);
    }

    @GetMapping("/orders/my")
    public List<ExchangeOrder> myOrders(@AuthenticationPrincipal AuthenticatedUser principal) {
        return query.myOrders(PrincipalGuard.require(principal).effectiveCompanyId());
    }

    @GetMapping("/orderbook")
    public ExchangeQueryUseCase.OrderBookView orderBook(@RequestParam(defaultValue = "20") int depth) {
        return query.orderBook(depth);
    }

    @GetMapping("/candles")
    public List<CandleView> candles(@RequestParam(defaultValue = "VM0038-USD") String market,
                                    @RequestParam(defaultValue = "5m") String interval,
                                    @RequestParam(required = false)
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                    @RequestParam(defaultValue = "200") int limit) {
        return query.candles(market, interval, from, limit);
    }

    @GetMapping("/trades")
    public List<TradeProposal> trades(@RequestParam(defaultValue = "50") int limit) {
        return query.trades(limit);
    }

    public record PlaceOrderRequest(
            @NotNull ExchangeSide side,
            @NotNull ExchangeOrderType type,
            @DecimalMin("0.0001") BigDecimal price,
            @NotNull @DecimalMin("1") Long quantity,
            Long holdingId) {
    }

    public record PlaceOrderResponse(Long orderId, ExchangeOrderStatus status, List<TradeProposal> fills) {
    }
}
