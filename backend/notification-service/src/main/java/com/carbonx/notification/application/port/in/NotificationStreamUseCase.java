package com.carbonx.notification.application.port.in;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Opens a server-side SSE subscription after the ticket has been consumed. */
public interface NotificationStreamUseCase {

    SseEmitter open(Long userId, Long companyId, Long lastEventId);
}
