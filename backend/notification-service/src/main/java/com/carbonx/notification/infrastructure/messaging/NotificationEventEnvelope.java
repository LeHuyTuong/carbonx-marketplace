package com.carbonx.notification.infrastructure.messaging;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

/** Wire shape published by the outbox relays of trading, registry and ledger services. */
record NotificationEventEnvelope(
        String eventId,
        String eventType,
        String aggregateType,
        String aggregateId,
        Instant occurredAt,
        String traceId,
        JsonNode data) {
}
