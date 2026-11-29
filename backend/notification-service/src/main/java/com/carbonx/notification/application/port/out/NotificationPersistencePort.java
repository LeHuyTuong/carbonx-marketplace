package com.carbonx.notification.application.port.out;

import com.carbonx.notification.application.model.NotificationRecord;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Notification log plus the processed_events idempotency ledger. */
public interface NotificationPersistencePort {

    /**
     * Inserts one or more rows for one event plus its single processed_events marker in one
     * transaction. Returns the persisted rows (with generated ids), or empty if already handled.
     */
    List<NotificationRecord> saveIfAbsent(List<NotificationRecord> records);

    List<NotificationRecord> findForRecipients(Long userId, Long companyId);

    long countUnread(Long userId, Long companyId);

    List<NotificationRecord> findAfter(Long userId, Long companyId, long lastEventId);

    Optional<Instant> createdAtOf(Long userId, Long companyId, long notificationId);

    void markRead(Long userId, Long companyId, long notificationId);

    void markAllRead(Long userId, Long companyId);
}
