package com.carbonx.trading.domain.exchange;

public enum ExchangeOrderStatus {
    OPEN,
    PARTIAL,
    FILLED,
    CANCELLED,
    REJECTED;

    public boolean isLive() {
        return this == OPEN || this == PARTIAL;
    }
}
