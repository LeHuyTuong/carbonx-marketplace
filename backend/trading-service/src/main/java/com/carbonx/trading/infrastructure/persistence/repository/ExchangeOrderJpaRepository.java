package com.carbonx.trading.infrastructure.persistence.repository;

import com.carbonx.trading.infrastructure.persistence.entity.ExchangeOrderJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExchangeOrderJpaRepository extends JpaRepository<ExchangeOrderJpaEntity, Long> {

    Optional<ExchangeOrderJpaEntity> findByIdempotencyKey(String idempotencyKey);

    List<ExchangeOrderJpaEntity> findTop100BySideAndStatusInOrderByPriceAscCreatedAtAsc(
            String side, List<String> statuses);

    List<ExchangeOrderJpaEntity> findTop100BySideAndStatusInOrderByPriceDescCreatedAtAsc(
            String side, List<String> statuses);

    List<ExchangeOrderJpaEntity> findByCompanyIdOrderByIdDesc(Long companyId);
}
