package com.carbonx.trading.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/** Externally supplied default platform commission, used until an ADMIN persists a new rate. */
@ConfigurationProperties(prefix = "carbonx.trading")
public record TradingFeeProperties(BigDecimal defaultFeeRate) {

    public static final BigDecimal FALLBACK_DEFAULT_FEE_RATE = new BigDecimal("0.0500");

    public TradingFeeProperties {
        defaultFeeRate = defaultFeeRate == null || defaultFeeRate.signum() < 0
                ? FALLBACK_DEFAULT_FEE_RATE
                : defaultFeeRate;
    }
}
