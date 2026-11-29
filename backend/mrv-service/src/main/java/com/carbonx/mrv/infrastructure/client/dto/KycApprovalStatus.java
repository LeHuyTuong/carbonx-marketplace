package com.carbonx.mrv.infrastructure.client.dto;

import java.util.Locale;

/**
 * KYC statuses exposed by identity-service. Mirrored here so the MRV adapter does not compare
 * provider responses against magic strings, and so an unknown upstream status fails closed.
 */
public enum KycApprovalStatus {
    PENDING,
    APPROVED,
    REJECTED;

    public static KycApprovalStatus parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
