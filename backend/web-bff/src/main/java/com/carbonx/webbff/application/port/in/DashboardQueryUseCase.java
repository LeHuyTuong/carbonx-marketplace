package com.carbonx.webbff.application.port.in;

import java.util.List;

/**
 * Inbound query port for the single-request dashboards served by the web BFF.
 * The BFF only aggregates downstream API data; it holds no database and no business rules.
 */
public interface DashboardQueryUseCase {

    DashboardView getDashboard(DashboardRole role);

    /** Path value -> role header installed by the API gateway after JWT verification. */
    enum DashboardRole {
        ADMIN("admin", "ROLE_ADMIN"),
        CVA("cva", "ROLE_CVA"),
        COMPANY("company", "ROLE_COMPANY");

        private final String path;
        private final String requiredRoleHeader;

        DashboardRole(String path, String requiredRoleHeader) {
            this.path = path;
            this.requiredRoleHeader = requiredRoleHeader;
        }

        public String path() {
            return path;
        }

        public String requiredRoleHeader() {
            return requiredRoleHeader;
        }

        public static DashboardRole fromPath(String path) {
            for (DashboardRole role : values()) {
                if (role.path.equals(path)) {
                    return role;
                }
            }
            return null;
        }
    }

    record DashboardMetric(String key, String label, Object value, String unit) {}

    record DashboardView(String role, List<DashboardMetric> metrics, List<String> degraded,
                         boolean partialData) {}
}
