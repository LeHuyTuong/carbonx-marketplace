package com.carbonx.notification.application.dto;

/** One-shot credential handed to EventSource; the ticket value itself is never logged. */
public record StreamTicketResponse(String ticket, long expiresInSeconds) {
}
