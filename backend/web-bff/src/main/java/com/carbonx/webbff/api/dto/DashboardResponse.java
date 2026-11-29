package com.carbonx.webbff.api.dto;

import java.util.List;

/** Wire contract for GET /api/web/dashboard/{role}. */
public record DashboardResponse(String role, List<Metric> metrics, List<String> degraded,
                                boolean partialData) {

    public record Metric(String key, String label, Object value, String unit) {}
}
