package com.carbonx.trading.application.port.out;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface ExchangeCandleRepositoryPort {

    void upsert(String market, String interval, Instant bucketStart, BigDecimal price, long quantity);

    List<CandleView> find(String market, String interval, Instant from, int limit);

    record CandleView(String market, String interval, Instant bucketStart, BigDecimal open,
                      BigDecimal high, BigDecimal low, BigDecimal close, long volume) {
    }
}
