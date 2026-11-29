package com.carbonx.notification.application.port.in;

import com.carbonx.notification.application.dto.StreamTicketResponse;
import com.carbonx.notification.application.model.StreamTicketPrincipal;

/** Issues and atomically consumes the short-lived, single-use SSE credential. */
public interface StreamTicketUseCase {

    StreamTicketResponse issueTicket(Long userId, Long companyId);

    /** Returns the ticket's recipient identity, or {@code null} when unknown/already consumed. */
    StreamTicketPrincipal consumeTicket(String ticket);
}
