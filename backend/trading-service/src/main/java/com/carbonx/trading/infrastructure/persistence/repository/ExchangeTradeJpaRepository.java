package com.carbonx.trading.infrastructure.persistence.repository;

import com.carbonx.trading.infrastructure.persistence.entity.ExchangeTradeJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExchangeTradeJpaRepository extends JpaRepository<ExchangeTradeJpaEntity, Long> {

    List<ExchangeTradeJpaEntity> findTop50ByOrderByTradedAtDesc();
}
