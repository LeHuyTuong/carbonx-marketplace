package com.carbonx.notification.infrastructure.messaging;

import com.carbonx.common.events.IntegrationEventType;
import com.carbonx.common.outbox.OutboxMessage;
import com.carbonx.common.outbox.OutboxStatus;
import com.carbonx.notification.application.port.in.NotificationEventConsumerPort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Kafka is at-least-once. The use case inserts processed_events in the same transaction as the
 * notification, so a redelivered eventId is a no-op. Retries/DLT remain the container's concern.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class IntegrationEventKafkaConsumer {

    private final ObjectMapper objectMapper;
    private final NotificationEventConsumerPort consumer;

    @KafkaListener(
            topics = {
                    "${carbonx.notification.topics.trading:trading.events}",
                    "${carbonx.notification.topics.registry:registry.events}",
                    "${carbonx.notification.topics.ledger:ledger.events}"
            },
            groupId = "${spring.kafka.consumer.group-id:notification-service}")
    public void onEvent(String payload) {
        NotificationEventEnvelope envelope;
        try {
            envelope = objectMapper.readValue(payload, NotificationEventEnvelope.class);
        } catch (JsonProcessingException ex) {
            log.warn("Dropping unreadable integration event payload");
            return;
        }
        if (envelope == null || envelope.eventId() == null || envelope.eventId().isBlank()
                || IntegrationEventType.fromWireName(envelope.eventType()).isEmpty()) {
            return;
        }

        String data = envelope.data() == null || envelope.data().isNull() ? "{}" : envelope.data().toString();
        consumer.onIntegrationEvent(new OutboxMessage(
                envelope.eventId(), envelope.aggregateType(), envelope.aggregateId(),
                envelope.eventType(), data, envelope.traceId(), OutboxStatus.PENDING, 0,
                envelope.occurredAt() != null ? envelope.occurredAt() : java.time.Instant.now()));
    }
}
