package com.carbonx.notification.application.model;

import java.time.Instant;

/**
 * Application-level notification log row. Deliberately not a JPA type: it crosses the API,
 * persistence and pub/sub boundaries. A row is addressed by user id, company id, or both.
 */
public record NotificationRecord(
        Long id,
        Long userId,
        Long companyId,
        String eventId,
        String eventType,
        String title,
        String message,
        String payloadJson,
        boolean read,
        Instant createdAt) {

    public NotificationRecord withId(Long newId) {
        return new NotificationRecord(newId, userId, companyId, eventId, eventType, title, message,
                payloadJson, read, createdAt);
    }

    public NotificationRecord markedRead() {
        return new NotificationRecord(id, userId, companyId, eventId, eventType, title, message,
                payloadJson, true, createdAt);
    }
}
