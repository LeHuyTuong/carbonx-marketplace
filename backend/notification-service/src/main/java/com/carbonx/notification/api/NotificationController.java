package com.carbonx.notification.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications")
public class NotificationController {

    private static final long SSE_TIMEOUT_MS = 60_000L;
    private final ScheduledExecutorService heartbeatExecutor =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "notification-sse-heartbeat");
                thread.setDaemon(true);
                return thread;
            });

    /**
     * Web SPA opens a fetch stream here with {@code Accept: text/event-stream}.
     * Emits a heartbeat every 25s so the connection stays open and the client can reconnect on drop.
     */
    @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to notification events (SSE)")
    public SseEmitter stream() {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        AtomicReference<ScheduledFuture<?>> task = new AtomicReference<>();
        task.set(heartbeatExecutor.scheduleAtFixedRate(() -> {
            try {
                emitter.send(SseEmitter.event()
                        .name("heartbeat")
                        .data(Map.of("at", Instant.now().toString())));
            } catch (Exception ex) {
                ScheduledFuture<?> future = task.get();
                if (future != null) {
                    future.cancel(false);
                }
            }
        }, 0, 25, TimeUnit.SECONDS));
        emitter.onCompletion(() -> cancel(task.get()));
        emitter.onTimeout(() -> {
            cancel(task.get());
            emitter.complete();
        });
        return emitter;
    }

    private static void cancel(ScheduledFuture<?> future) {
        if (future != null) {
            future.cancel(false);
        }
    }

    @GetMapping(value = "/unread-count", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Count unread notifications")
    public Map<String, Long> unreadCount() {
        return Map.of("count", 0L);
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Mark notification as read")
    public void markRead(@PathVariable Long id) {
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Mark all notifications as read")
    public void markAllRead() {
    }
}
