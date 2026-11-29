package com.carbonx.trading.application.port.in;

import com.carbonx.trading.application.port.out.ExchangeCandleRepositoryPort.CandleView;
import com.carbonx.trading.domain.exchange.ExchangeOrder;
import com.carbonx.trading.domain.exchange.TradeProposal;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface ExchangeQueryUseCase {

    OrderBookView orderBook(int depth);

    List<CandleView> candles(String market, String interval, Instant from, int limit);

    List<TradeProposal> trades(int limit);

    List<ExchangeOrder> myOrders(Long companyId);

    record Level(BigDecimal price, long quantity) {
    }

    record OrderBookView(List<Level> bids, List<Level> asks) {
    }
}
