package com.carbonx.trading.domain.exchange;

import java.math.BigDecimal;

/** A single fill produced by the engine; persistence and settlement happen outside this record. */
public record TradeProposal(
        Long buyOrderId,
        Long sellOrderId,
        BigDecimal price,
        long quantity,
        ExchangeSide takerSide
) {
}
