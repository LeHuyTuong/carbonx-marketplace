package com.carbonx.trading.infrastructure.persistence.entity;

import com.carbonx.common.persistence.AuditableJpaEntity;
import com.carbonx.trading.domain.exchange.ExchangeOrder;
import com.carbonx.trading.domain.exchange.ExchangeOrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "exchange_orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExchangeOrderJpaEntity extends AuditableJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_code", nullable = false, unique = true, length = 64)
    private String orderCode;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 128)
    private String idempotencyKey;

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "holding_id")
    private Long holdingId;

    @Column(nullable = false, length = 8)
    private String side;

    @Column(nullable = false, length = 8)
    private String type;

    @Column(precision = 18, scale = 4)
    private BigDecimal price;

    @Column(name = "hold_amount", precision = 18, scale = 4)
    private BigDecimal holdAmount;

    @Column(nullable = false)
    private long quantity;

    @Column(name = "filled_quantity", nullable = false)
    private long filledQuantity;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "hold_ref", length = 128)
    private String holdRef;

    @Version
    @Column(nullable = false)
    private Long version;

    public static ExchangeOrderJpaEntity empty() {
        return new ExchangeOrderJpaEntity();
    }

    public void apply(String orderCode, String idempotencyKey, Long userId, ExchangeOrder order, String holdRef) {
        this.orderCode = orderCode;
        this.idempotencyKey = idempotencyKey;
        this.companyId = order.companyId();
        this.userId = userId;
        this.holdingId = order.holdingId();
        this.side = order.side().name();
        this.type = order.type().name();
        this.price = order.price();
        this.holdAmount = order.holdAmount();
        this.quantity = order.quantity();
        this.filledQuantity = order.filledQuantity();
        this.status = order.status().name();
        this.holdRef = holdRef;
    }

    public void applyState(ExchangeOrder order) {
        this.filledQuantity = order.filledQuantity();
        this.status = order.status().name();
    }

    public ExchangeOrder toDomain() {
        return new ExchangeOrder(id, companyId, userId, holdingId,
                com.carbonx.trading.domain.exchange.ExchangeSide.valueOf(side),
                com.carbonx.trading.domain.exchange.ExchangeOrderType.valueOf(type),
                price, holdAmount, quantity, filledQuantity, ExchangeOrderStatus.valueOf(status),
                getCreatedAt() == null ? Instant.now() : getCreatedAt());
    }

    public String orderCode() {
        return orderCode;
    }

    public String idempotencyKey() {
        return idempotencyKey;
    }

    public Long userId() {
        return userId;
    }

    public String holdRef() {
        return holdRef;
    }
}
