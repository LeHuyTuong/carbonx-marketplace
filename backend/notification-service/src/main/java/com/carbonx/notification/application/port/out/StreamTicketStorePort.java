package com.carbonx.notification.application.port.out;

import com.carbonx.notification.application.model.StreamTicketPrincipal;

import java.time.Duration;

/** Redis-backed ticket store; consumption must be a single atomic get-and-delete. */
public interface StreamTicketStorePort {

    void save(String ticket, StreamTicketPrincipal principal, Duration ttl);

    StreamTicketPrincipal getAndDelete(String ticket);
}
