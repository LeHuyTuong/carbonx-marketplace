package com.carbonx.trading.application.port.in;

import com.carbonx.trading.domain.exchange.ExchangeOrder;
import com.carbonx.trading.domain.exchange.ExchangeOrderStatus;
import com.carbonx.trading.domain.exchange.ExchangeSide;
import com.carbonx.trading.domain.exchange.ExchangeOrderType;
import com.carbonx.trading.domain.exchange.TradeProposal;

import java.math.BigDecimal;
import java.util.List;

public interface ExchangeCommandUseCase {

    PlaceOrderResult place(Long companyId, Long userId, ExchangeSide side, ExchangeOrderType type,
                           BigDecimal price, long quantity, Long holdingId, String idempotencyKey);

    void cancel(Long companyId, Long orderId);

    record PlaceOrderResult(Long orderId, ExchangeOrderStatus status, List<TradeProposal> fills) {
    }
}
