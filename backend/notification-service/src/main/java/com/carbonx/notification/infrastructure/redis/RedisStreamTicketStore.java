package com.carbonx.notification.infrastructure.redis;

import com.carbonx.notification.application.model.StreamTicketPrincipal;
import com.carbonx.notification.application.port.out.StreamTicketStorePort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class RedisStreamTicketStore implements StreamTicketStorePort {

    static final String KEY_PREFIX = "carbonx:sse:ticket:";

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @Override
    public void save(String ticket, StreamTicketPrincipal principal, Duration ttl) {
        try {
            // Never log the ticket or its identity payload.
            redis.opsForValue().set(KEY_PREFIX + ticket,
                    objectMapper.writeValueAsString(principal), ttl);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot serialize stream ticket identity", ex);
        }
    }

    @Override
    public StreamTicketPrincipal getAndDelete(String ticket) {
        String raw = redis.opsForValue().getAndDelete(KEY_PREFIX + ticket);
        if (raw == null) {
            return null;
        }
        try {
            return objectMapper.readValue(raw, StreamTicketPrincipal.class);
        } catch (JsonProcessingException ex) {
            // Tickets issued before company support held only the user id.
            try {
                return StreamTicketPrincipal.of(Long.valueOf(raw), null);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
    }
}
