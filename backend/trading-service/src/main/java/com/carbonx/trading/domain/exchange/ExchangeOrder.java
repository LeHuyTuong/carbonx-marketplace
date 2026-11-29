package com.carbonx.trading.domain.exchange;

import com.carbonx.trading.domain.shared.DomainValidationException;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * An exchange order. Invariants live here (OOP-1): quantity/price are validated in the compact
 * constructor and state only changes through business methods that return a new instance.
 */
public record ExchangeOrder(
        Long id,
        Long companyId,
        Long userId,
        Long holdingId,
        ExchangeSide side,
        ExchangeOrderType type,
        BigDecimal price,
        BigDecimal holdAmount,
        long quantity,
        long filledQuantity,
        ExchangeOrderStatus status,
        Instant createdAt
) {

    public ExchangeOrder {
        if (companyId == null || userId == null || side == null || type == null || status == null || createdAt == null) {
            throw new DomainValidationException("companyId, userId, side, type, status and createdAt are required");
        }
        if (quantity <= 0) {
            throw new DomainValidationException("quantity must be positive");
        }
        if (filledQuantity < 0 || filledQuantity > quantity) {
            throw new DomainValidationException("filledQuantity must be between 0 and quantity");
        }
        if (type == ExchangeOrderType.LIMIT && (price == null || price.signum() <= 0)) {
            throw new DomainValidationException("LIMIT orders require a positive price");
        }
        if (type == ExchangeOrderType.MARKET && price != null) {
            throw new DomainValidationException("MARKET orders must not carry a price");
        }
    }

    public static ExchangeOrder limit(Long companyId, Long userId, ExchangeSide side, BigDecimal price,
                                      long quantity, Instant createdAt) {
        return new ExchangeOrder(null, companyId, userId, null, side, ExchangeOrderType.LIMIT, price,
                price.multiply(java.math.BigDecimal.valueOf(quantity)),
                quantity, 0L, ExchangeOrderStatus.OPEN, createdAt);
    }

    public static ExchangeOrder market(Long companyId, Long userId, ExchangeSide side, long quantity, Instant createdAt) {
        return new ExchangeOrder(null, companyId, userId, null, side, ExchangeOrderType.MARKET, null,
                null,
                quantity, 0L, ExchangeOrderStatus.OPEN, createdAt);
    }


    public static ExchangeOrder marketWithHold(Long companyId, Long userId, ExchangeSide side,
                                                BigDecimal holdAmount, long quantity, Instant createdAt) {
        return new ExchangeOrder(null, companyId, userId, null, side, ExchangeOrderType.MARKET,
                null, holdAmount, quantity, 0L, ExchangeOrderStatus.OPEN, createdAt);
    }

    public long remainingQuantity() {
        return quantity - filledQuantity;
    }

    public boolean isLive() {
        return status.isLive() && remainingQuantity() > 0;
    }

    public boolean canMatchWith(ExchangeOrder maker) {
        if (maker == null || !maker.isLive() || companyId.equals(maker.companyId())) {
            return false;
        }
        if (side == maker.side()) {
            return false;
        }
        if (type == ExchangeOrderType.MARKET || maker.type() == ExchangeOrderType.MARKET) {
            return true;
        }
        return side == ExchangeSide.BUY
                ? price.compareTo(maker.price()) >= 0
                : price.compareTo(maker.price()) <= 0;
    }

    /** Returns a new order with {@code qty} more filled; state is derived, never set directly. */
    public ExchangeOrder withFill(long qty) {
        if (qty <= 0 || qty > remainingQuantity()) {
            throw new DomainValidationException("fill quantity out of range: " + qty);
        }
        long nextFilled = filledQuantity + qty;
        ExchangeOrderStatus nextStatus = nextFilled == quantity
                ? ExchangeOrderStatus.FILLED
                : ExchangeOrderStatus.PARTIAL;
        return new ExchangeOrder(id, companyId, userId, holdingId, side, type, price, holdAmount, quantity, nextFilled, nextStatus, createdAt);
    }

    public ExchangeOrder withId(Long newId) {
        return new ExchangeOrder(newId, companyId, userId, holdingId, side, type, price, holdAmount, quantity, filledQuantity, status, createdAt);
    }

    public ExchangeOrder cancelled() {
        if (status == ExchangeOrderStatus.FILLED) {
            throw new DomainValidationException("Filled order cannot be cancelled");
        }
        return new ExchangeOrder(id, companyId, userId, holdingId, side, type, price, holdAmount, quantity, filledQuantity,
                ExchangeOrderStatus.CANCELLED, createdAt);
    }

    public ExchangeOrder rejected() {
        return new ExchangeOrder(id, companyId, userId, holdingId, side, type, price, holdAmount, quantity, filledQuantity,
                ExchangeOrderStatus.REJECTED, createdAt);
    }
}
