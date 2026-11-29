package com.carbonx.notification.application.dto;

import com.carbonx.notification.application.model.NotificationRecord;

import java.time.Instant;

/** Public JSON shape for the notification list; internal payload and eventId stay hidden. */
public record NotificationView(
        Long id,
        String eventType,
        String title,
        String message,
        boolean read,
        Instant createdAt) {

    public static NotificationView from(NotificationRecord record) {
        return new NotificationView(record.id(), record.eventType(), record.title(),
                record.message(), record.read(), record.createdAt());
    }
}
