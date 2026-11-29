package com.carbonx.trading.infrastructure.persistence.adapter;

import com.carbonx.trading.application.port.out.ExchangeCandleRepositoryPort;
import com.carbonx.trading.infrastructure.persistence.entity.ExchangeCandleJpaEntity;
import com.carbonx.trading.infrastructure.persistence.repository.ExchangeCandleJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ExchangeCandlePersistenceAdapter implements ExchangeCandleRepositoryPort {

    private final ExchangeCandleJpaRepository repository;

    @Override
    public void upsert(String market, String interval, Instant bucketStart, BigDecimal price, long quantity) {
        var entity = repository.findByMarketAndIntervalAndBucketStart(market, interval, bucketStart)
                .orElseGet(() -> ExchangeCandleJpaEntity.from(market, interval, bucketStart, price, quantity));
        if (entity.getId() != null) {
            entity.applyFill(price, quantity);
        }
        repository.save(entity);
    }

    @Override
    public List<CandleView> find(String market, String interval, Instant from, int limit) {
        return repository.findByMarketAndIntervalAndBucketStartGreaterThanEqualOrderByBucketStartAsc(
                        market, interval, from).stream()
                .limit(limit)
                .map(e -> new CandleView(e.getMarket(), e.getInterval(), e.getBucketStart(),
                        e.getOpen(), e.getHigh(), e.getLow(), e.getClose(), e.getVolume()))
                .toList();
    }
}
