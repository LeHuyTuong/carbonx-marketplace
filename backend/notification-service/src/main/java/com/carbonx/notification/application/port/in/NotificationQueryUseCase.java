package com.carbonx.notification.application.port.in;

import com.carbonx.notification.application.model.NotificationRecord;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Read side of the notification log, shared by the REST endpoints and SSE replay. */
public interface NotificationQueryUseCase {

    List<NotificationRecord> listFor(Long userId, Long companyId);

    long countUnread(Long userId, Long companyId);

    List<NotificationRecord> replayAfter(Long userId, Long companyId, long lastEventId);

    Optional<Instant> createdAtOf(Long userId, Long companyId, long notificationId);

    void markRead(Long userId, Long companyId, long notificationId);

    void markAllRead(Long userId, Long companyId);
}
