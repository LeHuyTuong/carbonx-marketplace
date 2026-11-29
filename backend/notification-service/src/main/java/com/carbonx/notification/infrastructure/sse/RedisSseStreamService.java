package com.carbonx.notification.infrastructure.sse;

import com.carbonx.notification.application.model.NotificationRecord;
import com.carbonx.notification.application.port.in.NotificationQueryUseCase;
import com.carbonx.notification.application.port.in.NotificationStreamUseCase;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Keeps the emitters of this instance and replays the DB log. Emitters are registered under both
 * their user and company keys so canonical company-id events reach the right browser. Redis
 * Pub/Sub only wakes the instance holding the connection; the log is what survives a disconnect.
 */
@Component
@RequiredArgsConstructor
public class RedisSseStreamService implements NotificationStreamUseCase {

    static final long TIMEOUT_MS = 60_000L;
    static final long HEARTBEAT_SECONDS = 25L;

    private final NotificationQueryUseCase query;
    private final ConcurrentMap<String, Set<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final ConcurrentMap<SseEmitter, Set<String>> emitterKeys = new ConcurrentHashMap<>();
    private final ScheduledExecutorService heartbeatExecutor =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "notification-sse-heartbeat");
                thread.setDaemon(true);
                return thread;
            });

    @Override
    public SseEmitter open(Long userId, Long companyId, Long lastEventId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        Set<String> keys = new HashSet<>();
        if (userId != null) {
            keys.add(userKey(userId));
        }
        if (companyId != null) {
            keys.add(companyKey(companyId));
        }
        for (String key : keys) {
            emitters.computeIfAbsent(key, ignored -> ConcurrentHashMap.newKeySet()).add(emitter);
        }
        emitterKeys.put(emitter, keys);

        AtomicReference<ScheduledFuture<?>> heartbeat = new AtomicReference<>();
        if (lastEventId != null) {
            for (NotificationRecord record : query.replayAfter(userId, companyId, lastEventId)) {
                send(emitter, record, heartbeat);
            }
        }

        heartbeat.set(heartbeatExecutor.scheduleAtFixedRate(() -> {
            try {
                emitter.send(SseEmitter.event()
                        .name("heartbeat")
                        .data(Map.of("at", Instant.now().toString())));
            } catch (Exception ex) {
                cleanup(emitter, heartbeat.get());
            }
        }, 0, HEARTBEAT_SECONDS, TimeUnit.SECONDS));

        emitter.onCompletion(() -> cleanup(emitter, heartbeat.get()));
        emitter.onTimeout(() -> {
            cleanup(emitter, heartbeat.get());
            try {
                emitter.complete();
            } catch (IllegalStateException ignored) {
                // Already completed by the client dropping the connection.
            }
        });
        emitter.onError(ex -> cleanup(emitter, heartbeat.get()));
        return emitter;
    }

    /** Invoked by the Redis listener for events published by any instance. */
    public void onNotification(NotificationRecord notification) {
        // One emitter may be registered under both keys; deliver each event exactly once.
        Set<SseEmitter> targets = Collections.newSetFromMap(new IdentityHashMap<>());
        if (notification.userId() != null) {
            addAll(targets, emitters.get(userKey(notification.userId())));
        }
        if (notification.companyId() != null) {
            addAll(targets, emitters.get(companyKey(notification.companyId())));
        }
        for (SseEmitter emitter : targets) {
            send(emitter, notification, null);
        }
    }

    private static void addAll(Set<SseEmitter> targets, Set<SseEmitter> local) {
        if (local != null) {
            targets.addAll(local);
        }
    }

    private void send(SseEmitter emitter, NotificationRecord record,
                      AtomicReference<ScheduledFuture<?>> heartbeat) {
        try {
            emitter.send(SseEmitter.event()
                    .id(String.valueOf(record.id()))
                    .name("notification")
                    .data(record));
        } catch (Exception ex) {
            cleanup(emitter, heartbeat == null ? null : heartbeat.get());
        }
    }

    private void cleanup(SseEmitter emitter, ScheduledFuture<?> heartbeat) {
        Set<String> keys = emitterKeys.remove(emitter);
        if (keys != null) {
            for (String key : keys) {
                Set<SseEmitter> local = emitters.get(key);
                if (local != null) {
                    local.remove(emitter);
                    if (local.isEmpty()) {
                        emitters.remove(key, local);
                    }
                }
            }
        }
        if (heartbeat != null) {
            heartbeat.cancel(false);
        }
    }

    private static String userKey(Long userId) {
        return "u:" + userId;
    }

    private static String companyKey(Long companyId) {
        return "c:" + companyId;
    }

    @PreDestroy
    void shutdown() {
        heartbeatExecutor.shutdownNow();
    }
}
