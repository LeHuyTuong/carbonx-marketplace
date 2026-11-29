package com.carbonx.trading.api.dto;

import com.carbonx.trading.domain.setting.TradingFeeSetting;

import java.math.BigDecimal;
import java.time.Instant;

/** Platform fee rate read/update contracts. */
public final class TradingFeeDtos {

    private TradingFeeDtos() {
    }

    public record UpdateTradingFeeRequest(BigDecimal feeRate, BigDecimal feePercent) {
    }

    public record TradingFeeResponse(BigDecimal feeRate, BigDecimal feePercent, Long updatedByUserId,
                                     Instant updatedAt) {
        public static TradingFeeResponse from(TradingFeeSetting setting) {
            return new TradingFeeResponse(setting.feeRate(), setting.feePercent(),
                    setting.updatedByUserId(), setting.updatedAt());
        }
    }
}
