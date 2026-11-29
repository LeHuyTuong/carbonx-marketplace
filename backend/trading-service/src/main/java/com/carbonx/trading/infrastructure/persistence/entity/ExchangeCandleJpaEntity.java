package com.carbonx.trading.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "exchange_candles", uniqueConstraints = @jakarta.persistence.UniqueConstraint(
        name = "uq_exchange_candle", columnNames = {"market", "candle_interval", "bucket_start"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExchangeCandleJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String market;

    @Column(name = "candle_interval", nullable = false, length = 8)
    private String interval;

    @Column(name = "bucket_start", nullable = false)
    private Instant bucketStart;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal open;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal high;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal low;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal close;

    @Column(nullable = false)
    private long volume;

    public static ExchangeCandleJpaEntity from(String market, String interval, Instant bucketStart,
                                               BigDecimal price, long quantity) {
        var entity = new ExchangeCandleJpaEntity();
        entity.market = market;
        entity.interval = interval;
        entity.bucketStart = bucketStart;
        entity.open = price;
        entity.high = price;
        entity.low = price;
        entity.close = price;
        entity.volume = quantity;
        return entity;
    }

    /** Updates OHLCV in place for a new fill in the same bucket. */
    public void applyFill(BigDecimal price, long quantity) {
        if (price.compareTo(high) > 0) high = price;
        if (price.compareTo(low) < 0) low = price;
        close = price;
        volume += quantity;
    }
}
