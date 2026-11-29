package com.carbonx.trading.infrastructure.persistence.entity;

import com.carbonx.trading.domain.exchange.TradeProposal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "exchange_trades")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExchangeTradeJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "buy_order_id", nullable = false)
    private Long buyOrderId;

    @Column(name = "sell_order_id", nullable = false)
    private Long sellOrderId;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal price;

    @Column(nullable = false)
    private long quantity;

    @Column(name = "taker_side", nullable = false, length = 8)
    private String takerSide;

    @Column(name = "traded_at", insertable = false, updatable = false)
    private Instant tradedAt;

    public static ExchangeTradeJpaEntity from(TradeProposal proposal) {
        var entity = new ExchangeTradeJpaEntity();
        entity.buyOrderId = proposal.buyOrderId();
        entity.sellOrderId = proposal.sellOrderId();
        entity.price = proposal.price();
        entity.quantity = proposal.quantity();
        entity.takerSide = proposal.takerSide().name();
        return entity;
    }

    public TradeProposal toProposal() {
        return new TradeProposal(buyOrderId, sellOrderId, price, quantity,
                com.carbonx.trading.domain.exchange.ExchangeSide.valueOf(takerSide));
    }
}
