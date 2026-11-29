package com.carbonx.trading.application.service;

import com.carbonx.common.domain.Money;
import com.carbonx.trading.api.dto.CompatDtos.CompatListingRequest;
import com.carbonx.trading.api.dto.CompatDtos.CompatOrderRequest;
import com.carbonx.trading.application.exception.TradingApplicationException;
import com.carbonx.trading.application.port.in.TradingCommandUseCase;
import com.carbonx.trading.application.port.in.TradingCommandUseCase.CreateListingCommand;
import com.carbonx.trading.application.port.in.TradingCommandUseCase.ExecuteOrderCommand;
import com.carbonx.trading.application.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Application-facing facade for the frontend compatibility payloads. Resolves the legacy flat and
 * nested shapes and validates them before delegating to the canonical CQRS command port, so the
 * controller only handles HTTP concerns.
 */
@Service
@RequiredArgsConstructor
public class MarketplaceCompatApplicationService {

    private final TradingCommandUseCase tradingCommandUseCase;

    public Long createListing(AuthenticatedUser caller, CompatListingRequest request) {
        Long holdingId = firstNonNull(request.holdingId(),
                request.data() == null ? null : request.data().holdingId(),
                request.batchId(),
                request.data() == null ? null : request.data().batchId());
        Long quantity = firstNonNull(request.quantity(), request.data() == null ? null : request.data().quantity());
        BigDecimal price = firstNonNull(request.pricePerCredit(),
                request.data() == null ? null : request.data().pricePerCredit());
        Instant expiresAt = firstNonNull(request.expiresAt(),
                request.data() == null ? null : request.data().expiresAt());
        if (holdingId == null || quantity == null || quantity <= 0 || price == null || price.signum() <= 0) {
            throw TradingApplicationException.badRequest(
                    "holdingId, positive quantity, and positive pricePerCredit are required");
        }
        return tradingCommandUseCase.createListing(new CreateListingCommand(
                caller.effectiveCompanyId(), caller.userId(), holdingId, quantity, Money.of(price), expiresAt));
    }

    public Long executeOrder(AuthenticatedUser caller, String idempotencyKey, CompatOrderRequest request) {
        Long listingId = firstNonNull(request.listingId(),
                request.data() == null ? null : request.data().listingId());
        Long quantity = firstNonNull(request.quantity(), request.data() == null ? null : request.data().quantity());
        if (listingId == null || quantity == null || quantity <= 0) {
            throw TradingApplicationException.badRequest("listingId and positive quantity are required");
        }
        String key = idempotencyKey == null || idempotencyKey.isBlank()
                ? "compat-" + UUID.randomUUID()
                : idempotencyKey;
        return tradingCommandUseCase.executeInstantBuyOrderSaga(new ExecuteOrderCommand(
                key, caller.effectiveCompanyId(), caller.userId(), listingId, quantity));
    }

    @SafeVarargs
    private static <T> T firstNonNull(T... values) {
        for (T value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }
}
