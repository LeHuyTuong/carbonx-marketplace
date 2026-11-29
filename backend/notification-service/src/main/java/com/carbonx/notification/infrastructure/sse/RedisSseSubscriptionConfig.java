package com.carbonx.notification.infrastructure.sse;

import com.carbonx.notification.application.model.NotificationRecord;
import com.carbonx.notification.application.port.out.NotificationFanOutPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/** Wires the shared Pub/Sub channel into the local SSE emitter registry. */
@Configuration
@Slf4j
public class RedisSseSubscriptionConfig {

    @Bean
    RedisMessageListenerContainer notificationStreamListenerContainer(
            RedisConnectionFactory connectionFactory,
            RedisSseStreamService streamService,
            ObjectMapper objectMapper) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener((message, channel) -> {
            try {
                NotificationRecord record = objectMapper.readValue(message.getBody(), NotificationRecord.class);
                streamService.onNotification(record);
            } catch (Exception ex) {
                log.warn("Ignoring malformed notification on Redis channel {}", channel, ex);
            }
        }, ChannelTopic.of(NotificationFanOutPort.CHANNEL));
        return container;
    }
}
