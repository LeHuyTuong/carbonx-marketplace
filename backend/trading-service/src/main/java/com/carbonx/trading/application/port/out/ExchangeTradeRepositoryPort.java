package com.carbonx.trading.application.port.out;

import com.carbonx.trading.domain.exchange.TradeProposal;

import java.util.List;

public interface ExchangeTradeRepositoryPort {

    TradeProposal save(TradeProposal proposal);

    List<TradeProposal> findRecent(int limit);
}
