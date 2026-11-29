package com.carbonx.trading.infrastructure.persistence.repository;

import com.carbonx.trading.infrastructure.persistence.entity.ExchangeCandleJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ExchangeCandleJpaRepository extends JpaRepository<ExchangeCandleJpaEntity, Long> {

    Optional<ExchangeCandleJpaEntity> findByMarketAndIntervalAndBucketStart(
            String market, String interval, Instant bucketStart);

    List<ExchangeCandleJpaEntity> findByMarketAndIntervalAndBucketStartGreaterThanEqualOrderByBucketStartAsc(
            String market, String interval, Instant from);
}
