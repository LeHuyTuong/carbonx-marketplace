package com.carbonx.notification.application.service;

import com.carbonx.notification.application.model.NotificationRecord;
import com.carbonx.notification.application.port.in.NotificationQueryUseCase;
import com.carbonx.notification.application.port.out.NotificationPersistencePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class NotificationQueryService implements NotificationQueryUseCase {

    private final NotificationPersistencePort persistence;

    @Override
    public List<NotificationRecord> listFor(Long userId, Long companyId) {
        return persistence.findForRecipients(userId, companyId);
    }

    @Override
    public long countUnread(Long userId, Long companyId) {
        return persistence.countUnread(userId, companyId);
    }

    @Override
    public List<NotificationRecord> replayAfter(Long userId, Long companyId, long lastEventId) {
        return persistence.findAfter(userId, companyId, lastEventId);
    }

    @Override
    public Optional<Instant> createdAtOf(Long userId, Long companyId, long notificationId) {
        return persistence.createdAtOf(userId, companyId, notificationId);
    }

    @Override
    public void markRead(Long userId, Long companyId, long notificationId) {
        persistence.markRead(userId, companyId, notificationId);
    }

    @Override
    public void markAllRead(Long userId, Long companyId) {
        persistence.markAllRead(userId, companyId);
    }
}
