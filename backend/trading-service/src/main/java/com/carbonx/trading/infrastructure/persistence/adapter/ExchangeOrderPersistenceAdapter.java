package com.carbonx.trading.infrastructure.persistence.adapter;

import com.carbonx.trading.application.port.out.ExchangeOrderRepositoryPort;
import com.carbonx.trading.domain.exchange.ExchangeOrder;
import com.carbonx.trading.domain.exchange.ExchangeOrderStatus;
import com.carbonx.trading.infrastructure.persistence.entity.ExchangeOrderJpaEntity;
import com.carbonx.trading.infrastructure.persistence.repository.ExchangeOrderJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ExchangeOrderPersistenceAdapter implements ExchangeOrderRepositoryPort {

    private static final List<String> LIVE = List.of(
            ExchangeOrderStatus.OPEN.name(), ExchangeOrderStatus.PARTIAL.name());

    private final ExchangeOrderJpaRepository repository;

    @Override
    public ExchangeOrder save(ExchangeOrder order, String orderCode, String idempotencyKey,
                              Long userId, String holdRef) {
        ExchangeOrderJpaEntity entity = order.id() == null
                ? ExchangeOrderJpaEntity.empty()
                : repository.findById(order.id()).orElseGet(ExchangeOrderJpaEntity::empty);
        if (entity.getId() == null) {
            entity.apply(orderCode, idempotencyKey, userId, order, holdRef);
        } else {
            entity.applyState(order);
        }
        return repository.save(entity).toDomain();
    }

    @Override
    public Optional<ExchangeOrder> findById(Long id) {
        return repository.findById(id).map(ExchangeOrderJpaEntity::toDomain);
    }

    @Override
    public Optional<ExchangeOrder> findByIdempotencyKey(String key) {
        return repository.findByIdempotencyKey(key).map(ExchangeOrderJpaEntity::toDomain);
    }

    @Override
    public List<ExchangeOrder> findLiveAsks() {
        return repository.findTop100BySideAndStatusInOrderByPriceAscCreatedAtAsc("SELL", LIVE).stream()
                .map(ExchangeOrderJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<ExchangeOrder> findLiveBids() {
        return repository.findTop100BySideAndStatusInOrderByPriceDescCreatedAtAsc("BUY", LIVE).stream()
                .map(ExchangeOrderJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<ExchangeOrder> findByCompanyId(Long companyId) {
        return repository.findByCompanyIdOrderByIdDesc(companyId).stream()
                .map(ExchangeOrderJpaEntity::toDomain)
                .toList();
    }
}
