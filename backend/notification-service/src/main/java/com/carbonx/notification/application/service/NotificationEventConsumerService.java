package com.carbonx.notification.application.service;

import com.carbonx.common.events.IntegrationEventType;
import com.carbonx.common.outbox.OutboxMessage;
import com.carbonx.notification.application.model.NotificationRecord;
import com.carbonx.notification.application.port.in.NotificationEventConsumerPort;
import com.carbonx.notification.application.port.out.NotificationFanOutPort;
import com.carbonx.notification.application.port.out.NotificationPersistencePort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Turns the four supported integration events into notification log rows. The DB writes and the
 * single processed_events marker are one transaction; Redis fan-out happens only after that
 * commit, so a replayed eventId never produces a second row or a second event.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationEventConsumerService implements NotificationEventConsumerPort {

    private static final Set<IntegrationEventType> SUPPORTED = EnumSet.of(
            IntegrationEventType.TRADING_ORDER_SETTLED,
            IntegrationEventType.TRADING_ORDER_COMPENSATED,
            IntegrationEventType.REGISTRY_CREDIT_BATCH_ISSUED,
            IntegrationEventType.LEDGER_PROFIT_DISTRIBUTED);

    private static final String[] USER_KEYS = {
            "recipientUserId", "userId", "evOwnerId", "buyerUserId", "sellerUserId"
    };
    private static final String[] COMPANY_KEYS = {
            "buyerCompanyId", "sellerCompanyId", "issuerCompanyId"
    };

    private final NotificationPersistencePort persistence;
    private final NotificationFanOutPort fanOut;
    private final ObjectMapper objectMapper;

    @Override
    public void onIntegrationEvent(OutboxMessage message) {
        if (message == null || message.eventId() == null || message.eventId().isBlank()) {
            return;
        }
        IntegrationEventType type = IntegrationEventType.fromWireName(message.eventType()).orElse(null);
        if (type == null || !SUPPORTED.contains(type)) {
            return;
        }

        JsonNode data;
        try {
            data = objectMapper.readTree(message.payloadJson());
        } catch (JsonProcessingException | IllegalArgumentException ex) {
            log.warn("Dropping unreadable payload for integration event {}", message.eventId());
            return;
        }
        if (data == null || data.isNull()) {
            return;
        }

        String[] text = describe(type, data);
        Instant occurredAt = message.createdAt() != null ? message.createdAt() : Instant.now();
        List<NotificationRecord> records = recordsFor(data, message, type, text, occurredAt);
        if (records.isEmpty()) {
            log.warn("No recipient id in payload of {}; event {} left unnotified",
                    type.wireName(), message.eventId());
            return;
        }

        persistence.saveIfAbsent(records).forEach(fanOut::publish);
    }

    /** A user id wins; otherwise notify each distinct company named in the event body. */
    private List<NotificationRecord> recordsFor(JsonNode data, OutboxMessage message,
                                                 IntegrationEventType type, String[] text,
                                                 Instant occurredAt) {
        List<NotificationRecord> records = new ArrayList<>();
        Long userId = firstLong(data, USER_KEYS);
        if (userId != null) {
            records.add(newRecord(null, userId, null, message, type, text, occurredAt));
            return records;
        }

        LinkedHashSet<Long> companies = new LinkedHashSet<>();
        Long explicitCompany = firstLong(data, new String[]{"companyId"});
        if (explicitCompany != null) {
            companies.add(explicitCompany);
        } else {
            for (String key : COMPANY_KEYS) {
                Long companyId = firstLong(data, new String[]{key});
                if (companyId != null) {
                    companies.add(companyId);
                }
            }
        }
        for (Long companyId : companies) {
            records.add(newRecord(null, null, companyId, message, type, text, occurredAt));
        }
        return records;
    }

    private NotificationRecord newRecord(Long id, Long userId, Long companyId, OutboxMessage message,
                                         IntegrationEventType type, String[] text, Instant occurredAt) {
        return new NotificationRecord(id, userId, companyId, message.eventId(), type.wireName(),
                text[0], text[1], message.payloadJson(), false, occurredAt);
    }

    private static Long firstLong(JsonNode data, String[] keys) {
        for (String key : keys) {
            JsonNode value = data.get(key);
            if (value != null && value.canConvertToLong()) {
                return value.asLong();
            }
        }
        return null;
    }

    private String[] describe(IntegrationEventType type, JsonNode data) {
        return switch (type) {
            case TRADING_ORDER_SETTLED -> new String[]{
                    "Đơn hàng thanh toán thành công",
                    "Đơn " + text(data, "orderCode") + " đã thanh toán thành công."};
            case TRADING_ORDER_COMPENSATED -> new String[]{
                    "Đơn hàng đã được hoàn",
                    "Đơn " + text(data, "orderCode") + " đã bị hủy và được hoàn tiền."};
            case REGISTRY_CREDIT_BATCH_ISSUED -> new String[]{
                    "Lô tín chỉ đã được phát hành",
                    "Lô " + text(data, "batchCode") + " đã được phát hành."};
            case LEDGER_PROFIT_DISTRIBUTED -> new String[]{
                    "Đã nhận chia lợi nhuận",
                    "Khoản chia lợi nhuận từ lô " + text(data, "batchCode") + " đã được chuyển."};
            default -> throw new IllegalStateException("Unsupported notification event type " + type);
        };
    }

    private static String text(JsonNode data, String key) {
        JsonNode value = data.get(key);
        return value == null || value.isNull() ? "" : value.asText();
    }
}
