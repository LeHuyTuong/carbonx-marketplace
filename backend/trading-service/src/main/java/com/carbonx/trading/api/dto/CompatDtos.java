package com.carbonx.trading.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** Wire contracts for the frontend-compatible marketplace/order facade. */
public final class CompatDtos {

    private CompatDtos() {
    }

    public record CompatListingPayload(Long holdingId, Long batchId, Long quantity, BigDecimal pricePerCredit,
                                       Instant expiresAt) {
    }

    public record CompatListingRequest(Long holdingId, Long batchId, Long quantity, BigDecimal pricePerCredit,
                                       Instant expiresAt, CompatListingPayload data) {
    }

    public record CompatOrderPayload(Long listingId, Long quantity) {
    }

    public record CompatOrderRequest(Long listingId, Long quantity, CompatOrderPayload data) {
    }
}
