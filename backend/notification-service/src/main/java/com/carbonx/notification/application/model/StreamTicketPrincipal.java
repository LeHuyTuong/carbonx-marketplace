package com.carbonx.notification.application.model;

/** Identity carried by a one-shot ticket: user from X-User-Id, company from X-Company-Id. */
public record StreamTicketPrincipal(Long userId, Long companyId) {

    public static StreamTicketPrincipal of(Long userId, Long companyId) {
        return new StreamTicketPrincipal(userId, companyId);
    }
}
