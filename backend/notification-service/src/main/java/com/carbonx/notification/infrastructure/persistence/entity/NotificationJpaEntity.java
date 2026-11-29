package com.carbonx.notification.infrastructure.persistence.entity;

import com.carbonx.notification.application.model.NotificationRecord;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** JPA row of {@code notifications}; a row belongs to a user and/or a company. */
@Entity
@Table(name = "notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "company_id")
    private Long companyId;

    @Column(name = "event_id", length = 64)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Column(name = "payload_json", columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static NotificationJpaEntity from(NotificationRecord record) {
        NotificationJpaEntity entity = new NotificationJpaEntity();
        entity.userId = record.userId();
        entity.companyId = record.companyId();
        entity.eventId = record.eventId();
        entity.eventType = record.eventType();
        entity.title = record.title();
        entity.message = record.message();
        entity.payloadJson = record.payloadJson();
        entity.read = record.read();
        entity.createdAt = record.createdAt() != null ? record.createdAt() : Instant.now();
        return entity;
    }

    public NotificationRecord toRecord() {
        return new NotificationRecord(id, userId, companyId, eventId, eventType, title, message,
                payloadJson, read, createdAt);
    }

    public void markRead() {
        this.read = true;
    }
}
