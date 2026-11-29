package com.carbonx.trading.infrastructure.persistence.adapter;

import com.carbonx.trading.application.port.out.ExchangeTradeRepositoryPort;
import com.carbonx.trading.domain.exchange.TradeProposal;
import com.carbonx.trading.infrastructure.persistence.entity.ExchangeTradeJpaEntity;
import com.carbonx.trading.infrastructure.persistence.repository.ExchangeTradeJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ExchangeTradePersistenceAdapter implements ExchangeTradeRepositoryPort {

    private final ExchangeTradeJpaRepository repository;

    @Override
    public TradeProposal save(TradeProposal proposal) {
        return repository.save(ExchangeTradeJpaEntity.from(proposal)).toProposal();
    }

    @Override
    public List<TradeProposal> findRecent(int limit) {
        return repository.findTop50ByOrderByTradedAtDesc().stream()
                .limit(limit)
                .map(ExchangeTradeJpaEntity::toProposal)
                .toList();
    }
}
