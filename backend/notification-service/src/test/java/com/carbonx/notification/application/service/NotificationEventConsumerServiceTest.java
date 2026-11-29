package com.carbonx.notification.application.service;

import com.carbonx.common.outbox.OutboxMessage;
import com.carbonx.common.outbox.OutboxStatus;
import com.carbonx.notification.application.model.NotificationRecord;
import com.carbonx.notification.application.port.out.NotificationFanOutPort;
import com.carbonx.notification.application.port.out.NotificationPersistencePort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationEventConsumerServiceTest {

    /** In-memory stand-in for the transactional processed_events + notifications insert. */
    private static final class RecordingPersistence implements NotificationPersistencePort {
        private final Map<String, List<NotificationRecord>> rowsByEvent = new LinkedHashMap<>();
        private long nextId = 1L;

        @Override
        public List<NotificationRecord> saveIfAbsent(List<NotificationRecord> records) {
            if (records.isEmpty()) {
                return List.of();
            }
            String eventId = records.get(0).eventId();
            if (rowsByEvent.containsKey(eventId)) {
                return List.of();
            }
            List<NotificationRecord> saved = records.stream()
                    .map(record -> record.withId(nextId++))
                    .toList();
            rowsByEvent.put(eventId, saved);
            return saved;
        }

        List<NotificationRecord> rows() {
            return rowsByEvent.values().stream().flatMap(List::stream).toList();
        }

        @Override
        public List<NotificationRecord> findForRecipients(Long userId, Long companyId) {
            return rows();
        }

        @Override
        public long countUnread(Long userId, Long companyId) {
            return rows().size();
        }

        @Override
        public List<NotificationRecord> findAfter(Long userId, Long companyId, long lastEventId) {
            return List.of();
        }

        @Override
        public Optional<Instant> createdAtOf(Long userId, Long companyId, long notificationId) {
            return Optional.empty();
        }

        @Override
        public void markRead(Long userId, Long companyId, long notificationId) {
        }

        @Override
        public void markAllRead(Long userId, Long companyId) {
        }
    }

    private static final class RecordingFanOut implements NotificationFanOutPort {
        private final List<NotificationRecord> published = new ArrayList<>();

        @Override
        public void publish(NotificationRecord notification) {
            published.add(notification);
        }
    }

    private static NotificationEventConsumerService service(RecordingPersistence persistence,
                                                            RecordingFanOut fanOut) {
        return new NotificationEventConsumerService(persistence, fanOut, new ObjectMapper());
    }

    private static OutboxMessage event(String eventId, String type, String payload) {
        return new OutboxMessage(eventId, "TradeOrder", "11", type, payload,
                "trace-1", OutboxStatus.PENDING, 0, Instant.now());
    }

    @Test
    void duplicateEventIdDoesNotCreateSecondRowOrSecondRedisEvent() {
        RecordingPersistence persistence = new RecordingPersistence();
        RecordingFanOut fanOut = new RecordingFanOut();
        NotificationEventConsumerService consumer = service(persistence, fanOut);
        OutboxMessage event = event("evt-1", "trading.order.settled",
                "{\"orderCode\":\"OD-1\",\"recipientUserId\":42}");

        consumer.onIntegrationEvent(event);
        consumer.onIntegrationEvent(event);

        assertThat(persistence.rows()).hasSize(1);
        assertThat(fanOut.published).hasSize(1);
        assertThat(fanOut.published.get(0).userId()).isEqualTo(42L);
        assertThat(fanOut.published.get(0).id()).isNotNull();
    }

    @Test
    void companyOnlyEventCreatesNotificationForThatCompany() {
        RecordingPersistence persistence = new RecordingPersistence();
        RecordingFanOut fanOut = new RecordingFanOut();

        service(persistence, fanOut).onIntegrationEvent(event(
                "evt-2", "registry.credit-batch.issued",
                "{\"batchCode\":\"CB-1\",\"issuerCompanyId\":7}"));

        assertThat(persistence.rows()).singleElement().satisfies(row -> {
            assertThat(row.userId()).isNull();
            assertThat(row.companyId()).isEqualTo(7L);
        });
        assertThat(fanOut.published).hasSize(1);
        assertThat(fanOut.published.get(0).companyId()).isEqualTo(7L);
    }

    @Test
    void buyerAndSellerBothReceiveNotificationAndReplayStaysIdempotent() {
        RecordingPersistence persistence = new RecordingPersistence();
        RecordingFanOut fanOut = new RecordingFanOut();
        OutboxMessage event = event("evt-3", "trading.order.settled",
                "{\"orderCode\":\"OD-2\",\"buyerCompanyId\":11,\"sellerCompanyId\":22}");
        NotificationEventConsumerService consumer = service(persistence, fanOut);

        consumer.onIntegrationEvent(event);
        consumer.onIntegrationEvent(event);

        assertThat(persistence.rows()).extracting(NotificationRecord::companyId)
                .containsExactly(11L, 22L);
        assertThat(fanOut.published).extracting(NotificationRecord::companyId)
                .containsExactly(11L, 22L);
    }

    @Test
    void unsupportedEventIsIgnored() {
        RecordingPersistence persistence = new RecordingPersistence();
        RecordingFanOut fanOut = new RecordingFanOut();

        service(persistence, fanOut).onIntegrationEvent(event(
                "evt-4", "identity.vehicle.registered", "{\"recipientUserId\":42}"));

        assertThat(persistence.rows()).isEmpty();
        assertThat(fanOut.published).isEmpty();
    }
}
