package com.carbonx.notification.infrastructure.persistence.adapter;

import com.carbonx.notification.application.model.NotificationRecord;
import com.carbonx.notification.application.port.out.NotificationPersistencePort;
import com.carbonx.notification.infrastructure.persistence.entity.NotificationJpaEntity;
import com.carbonx.notification.infrastructure.persistence.entity.ProcessedEventJpaEntity;
import com.carbonx.notification.infrastructure.persistence.repository.NotificationJpaRepository;
import com.carbonx.notification.infrastructure.persistence.repository.ProcessedEventJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class NotificationPersistenceAdapter implements NotificationPersistencePort {

    private final NotificationJpaRepository notifications;
    private final ProcessedEventJpaRepository processedEvents;

    @Override
    @Transactional
    public List<NotificationRecord> saveIfAbsent(List<NotificationRecord> records) {
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        String eventId = records.get(0).eventId();
        if (processedEvents.existsById(eventId)) {
            return List.of();
        }
        try {
            // Flush here so a concurrent replay losing the PK race cannot insert a second row.
            processedEvents.saveAndFlush(ProcessedEventJpaEntity.of(eventId));
        } catch (DataIntegrityViolationException ex) {
            return List.of();
        }
        return records.stream()
                .map(record -> notifications.saveAndFlush(NotificationJpaEntity.from(record)).toRecord())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationRecord> findForRecipients(Long userId, Long companyId) {
        return notifications.findForRecipients(userId, companyId).stream()
                .map(NotificationJpaEntity::toRecord)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(Long userId, Long companyId) {
        return notifications.countUnreadForRecipients(userId, companyId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationRecord> findAfter(Long userId, Long companyId, long lastEventId) {
        return notifications.findAfterForRecipients(userId, companyId, lastEventId).stream()
                .map(NotificationJpaEntity::toRecord)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Instant> createdAtOf(Long userId, Long companyId, long notificationId) {
        return notifications.findByIdForRecipients(notificationId, userId, companyId)
                .map(NotificationJpaEntity::getCreatedAt);
    }

    @Override
    @Transactional
    public void markRead(Long userId, Long companyId, long notificationId) {
        notifications.findByIdForRecipients(notificationId, userId, companyId)
                .ifPresent(NotificationJpaEntity::markRead);
    }

    @Override
    @Transactional
    public void markAllRead(Long userId, Long companyId) {
        notifications.findForRecipients(userId, companyId).stream()
                .filter(entity -> !entity.isRead())
                .forEach(NotificationJpaEntity::markRead);
    }
}
