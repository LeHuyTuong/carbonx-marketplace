package com.carbonx.notification.api;

import com.carbonx.notification.application.dto.NotificationView;
import com.carbonx.notification.application.dto.StreamTicketResponse;
import com.carbonx.notification.application.model.StreamTicketPrincipal;
import com.carbonx.notification.application.port.in.NotificationQueryUseCase;
import com.carbonx.notification.application.port.in.NotificationStreamUseCase;
import com.carbonx.notification.application.port.in.StreamTicketUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications")
public class NotificationController {

    private static final Duration RETENTION = Duration.ofDays(30);
    private static final String STOP_FRAME = "event: stop\ndata: {\"reason\":\"gap\"}\n\n";
    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_COMPANY_ID = "X-Company-Id";
    private static final String HEADER_USER_EMAIL = "X-User-Email";
    private static final String HEADER_USER_ROLE = "X-User-Role";

    private final StreamTicketUseCase streamTicketUseCase;
    private final NotificationStreamUseCase streamUseCase;
    private final NotificationQueryUseCase queryUseCase;

    /** Identity headers are set by the gateway after JWT verification. */
    @PostMapping(value = "/stream-ticket", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Issue a single-use, 60s SSE stream ticket")
    public ResponseEntity<StreamTicketResponse> streamTicket(
            @RequestHeader(value = HEADER_USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = HEADER_COMPANY_ID, required = false) String companyIdHeader,
            @RequestHeader(value = HEADER_USER_EMAIL, required = false) String emailHeader,
            @RequestHeader(value = HEADER_USER_ROLE, required = false) String roleHeader) {
        if (isBlank(userIdHeader) || isBlank(emailHeader) || isBlank(roleHeader)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing verified identity headers");
        }
        Long userId;
        try {
            userId = Long.valueOf(userIdHeader.trim());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid identity header");
        }
        // Never log the issued ticket or its identity payload.
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(streamTicketUseCase.issueTicket(userId, parseOptionalId(companyIdHeader)));
    }

    /**
     * The ticket is the credential here: EventSource cannot send an Authorization header, so no
     * JWT belongs in this URL. Consuming the ticket is atomic and single-use.
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to notifications with a one-shot ticket")
    public ResponseEntity<SseEmitter> stream(
            @RequestParam("ticket") String ticket,
            @RequestHeader(value = "Last-Event-ID", required = false) String lastEventIdHeader) {
        StreamTicketPrincipal principal = streamTicketUseCase.consumeTicket(ticket);
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or consumed stream ticket");
        }

        Long lastEventId = null;
        if (!isBlank(lastEventIdHeader)) {
            try {
                lastEventId = Long.valueOf(lastEventIdHeader.trim());
            } catch (NumberFormatException ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Last-Event-ID");
            }
            Optional<Instant> originalTime = queryUseCase.createdAtOf(
                    principal.userId(), principal.companyId(), lastEventId);
            if (originalTime.isEmpty()
                    || originalTime.get().isBefore(Instant.now().minus(RETENTION))) {
                throw new NotificationGapException();
            }
        }

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .cacheControl(CacheControl.noStore())
                .body(streamUseCase.open(principal.userId(), principal.companyId(), lastEventId));
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "List notifications of the current user/company")
    public List<NotificationView> list(
            @RequestHeader(value = HEADER_USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = HEADER_COMPANY_ID, required = false) String companyIdHeader) {
        return queryUseCase.listFor(parseOptionalId(userIdHeader), parseOptionalId(companyIdHeader)).stream()
                .map(NotificationView::from)
                .toList();
    }

    @GetMapping(value = "/unread-count", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Count unread notifications")
    public Map<String, Long> unreadCount(
            @RequestHeader(value = HEADER_USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = HEADER_COMPANY_ID, required = false) String companyIdHeader) {
        return Map.of("count", queryUseCase.countUnread(
                parseOptionalId(userIdHeader), parseOptionalId(companyIdHeader)));
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Mark notification as read")
    public ResponseEntity<Void> markRead(
            @PathVariable Long id,
            @RequestHeader(value = HEADER_USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = HEADER_COMPANY_ID, required = false) String companyIdHeader) {
        queryUseCase.markRead(parseOptionalId(userIdHeader), parseOptionalId(companyIdHeader), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<Void> markAllRead(
            @RequestHeader(value = HEADER_USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = HEADER_COMPANY_ID, required = false) String companyIdHeader) {
        queryUseCase.markAllRead(parseOptionalId(userIdHeader), parseOptionalId(companyIdHeader));
        return ResponseEntity.noContent().build();
    }

    /** EventSource cannot read a 204 status, so give it a terminator frame instead. */
    @ExceptionHandler(NotificationGapException.class)
    ResponseEntity<String> handleGap(jakarta.servlet.http.HttpServletRequest request) {
        if (acceptsEventStream(request.getHeader("Accept"))) {
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_EVENT_STREAM)
                    .cacheControl(CacheControl.noStore())
                    .body(STOP_FRAME);
        }
        return ResponseEntity.noContent().build();
    }

    static final class NotificationGapException extends RuntimeException {
    }

    private static boolean acceptsEventStream(String acceptHeader) {
        return acceptHeader != null && acceptHeader.contains(MediaType.TEXT_EVENT_STREAM_VALUE);
    }

    private static Long parseOptionalId(String raw) {
        if (isBlank(raw)) {
            return null;
        }
        try {
            return Long.valueOf(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
