package com.carbonx.trading.application.port.out;

import com.carbonx.trading.domain.exchange.ExchangeOrder;

import java.util.List;
import java.util.Optional;

public interface ExchangeOrderRepositoryPort {

    ExchangeOrder save(ExchangeOrder order, String orderCode, String idempotencyKey,
                       Long userId, String holdRef);

    Optional<ExchangeOrder> findById(Long id);

    Optional<ExchangeOrder> findByIdempotencyKey(String key);

    /** Live asks sorted best price first (for BUY takers). */
    List<ExchangeOrder> findLiveAsks();

    /** Live bids sorted best price first (for SELL takers). */
    List<ExchangeOrder> findLiveBids();

    List<ExchangeOrder> findByCompanyId(Long companyId);
}
