package com.carbonx.trading.domain.exchange;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Test-first catalog M1–M5; chạy đỏ trước khi có implementation. */
class PriceTimeMatchingEngineTest {

    private static final Instant NOW = Instant.parse("2026-11-29T00:00:00Z");

    private static ExchangeOrder order(long id, long companyId, ExchangeSide side, ExchangeOrderType type,
                                       String price, long qty, Instant createdAt) {
        return new ExchangeOrder(id, companyId, companyId, null, side, type,
                price == null ? null : new BigDecimal(price),
                price == null ? null : new BigDecimal(price).multiply(BigDecimal.valueOf(qty)), qty, 0L,
                ExchangeOrderStatus.OPEN, createdAt);
    }

    @Test
    void m1MatchesBestPriceAcrossDifferentCompanies() {
        var taker = order(1, 10, ExchangeSide.BUY, ExchangeOrderType.LIMIT, "9.50", 100, NOW);
        var maker = order(2, 20, ExchangeSide.SELL, ExchangeOrderType.LIMIT, "9.50", 100, NOW);

        var fills = new PriceTimeMatchingEngine().match(taker, List.of(maker));

        assertThat(fills).hasSize(1);
        assertThat(fills.get(0).price()).isEqualByComparingTo("9.50");
        assertThat(fills.get(0).quantity()).isEqualTo(100);
        assertThat(fills.get(0).buyOrderId()).isEqualTo(1L);
        assertThat(fills.get(0).sellOrderId()).isEqualTo(2L);
    }

    @Test
    void m2PartialFillLeavesRemainderOpen() {
        var taker = order(1, 10, ExchangeSide.SELL, ExchangeOrderType.LIMIT, "9.50", 150, NOW);
        var maker = order(2, 20, ExchangeSide.BUY, ExchangeOrderType.LIMIT, "9.50", 100, NOW);

        var fills = new PriceTimeMatchingEngine().match(taker, List.of(maker));

        assertThat(fills).hasSize(1);
        assertThat(fills.get(0).quantity()).isEqualTo(100);
        assertThat(taker.remainingQuantity() - fills.get(0).quantity()).isEqualTo(50);
    }

    @Test
    void m3SamePriceOlderOrderFillsFirst() {
        var older = order(2, 20, ExchangeSide.SELL, ExchangeOrderType.LIMIT, "9.50", 30, NOW.minus(1, ChronoUnit.MINUTES));
        var newer = order(3, 30, ExchangeSide.SELL, ExchangeOrderType.LIMIT, "9.50", 30, NOW);
        var taker = order(1, 10, ExchangeSide.BUY, ExchangeOrderType.LIMIT, "9.50", 30, NOW);

        var fills = new PriceTimeMatchingEngine().match(taker, List.of(newer, older));

        assertThat(fills).hasSize(1);
        assertThat(fills.get(0).sellOrderId()).isEqualTo(2L);
    }

    @Test
    void m4NeverMatchesSameCompany() {
        var taker = order(1, 10, ExchangeSide.BUY, ExchangeOrderType.LIMIT, "9.50", 100, NOW);
        var own = order(2, 10, ExchangeSide.SELL, ExchangeOrderType.LIMIT, "9.50", 100, NOW);

        var fills = new PriceTimeMatchingEngine().match(taker, List.of(own));

        assertThat(fills).isEmpty();
    }

    @Test
    void m5MarketWithNoLiquidityHasNoFills() {
        var taker = order(1, 10, ExchangeSide.BUY, ExchangeOrderType.MARKET, null, 100, NOW);

        var fills = new PriceTimeMatchingEngine().match(taker, List.of());

        assertThat(fills).isEmpty();
    }

    @Test
    void limitBuyIgnoresAsksAboveItsPrice() {
        var taker = order(1, 10, ExchangeSide.BUY, ExchangeOrderType.LIMIT, "9.00", 100, NOW);
        var expensive = order(2, 20, ExchangeSide.SELL, ExchangeOrderType.LIMIT, "9.50", 100, NOW);

        assertThat(new PriceTimeMatchingEngine().match(taker, List.of(expensive))).isEmpty();
    }
}
