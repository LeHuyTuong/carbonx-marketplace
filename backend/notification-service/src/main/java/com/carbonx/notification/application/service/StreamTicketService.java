package com.carbonx.notification.application.service;

import com.carbonx.notification.application.dto.StreamTicketResponse;
import com.carbonx.notification.application.model.StreamTicketPrincipal;
import com.carbonx.notification.application.port.in.StreamTicketUseCase;
import com.carbonx.notification.application.port.out.StreamTicketStorePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

/** Ticket lifetime and one-shot semantics live here; Redis only stores/atomically removes keys. */
@Service
@RequiredArgsConstructor
public class StreamTicketService implements StreamTicketUseCase {

    static final Duration TICKET_TTL = Duration.ofSeconds(60);

    private final StreamTicketStorePort store;

    @Override
    public StreamTicketResponse issueTicket(Long userId, Long companyId) {
        String ticket = UUID.randomUUID().toString();
        store.save(ticket, StreamTicketPrincipal.of(userId, companyId), TICKET_TTL);
        // The ticket value and its identity payload are intentionally never logged.
        return new StreamTicketResponse(ticket, TICKET_TTL.toSeconds());
    }

    @Override
    public StreamTicketPrincipal consumeTicket(String ticket) {
        if (ticket == null || ticket.isBlank()) {
            return null;
        }
        return store.getAndDelete(ticket.trim());
    }
}
