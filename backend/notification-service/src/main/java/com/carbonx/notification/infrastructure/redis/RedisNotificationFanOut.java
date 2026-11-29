package com.carbonx.notification.infrastructure.redis;

import com.carbonx.notification.application.model.NotificationRecord;
import com.carbonx.notification.application.port.out.NotificationFanOutPort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Pub/Sub is at-most-once; the DB log in NotificationPersistenceAdapter is the replay source. */
@Component
@RequiredArgsConstructor
public class RedisNotificationFanOut implements NotificationFanOutPort {

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @Override
    public void publish(NotificationRecord notification) {
        try {
            redis.convertAndSend(CHANNEL, objectMapper.writeValueAsString(notification));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot serialize notification " + notification.eventId(), ex);
        }
    }
}
