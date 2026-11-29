package com.carbonx.webbff.api;

import com.carbonx.webbff.api.dto.DashboardResponse;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardMetric;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardRole;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardView;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Single dashboard request per role. JWT verification belongs to the gateway; this boundary only
 * checks the gateway-installed role header and aggregates downstream API reads.
 */
@RestController
@RequestMapping("/api/web/dashboard")
public class DashboardController {

    static final String ROLE_HEADER = "X-User-Role";

    private final DashboardQueryUseCase queryUseCase;

    public DashboardController(DashboardQueryUseCase queryUseCase) {
        this.queryUseCase = queryUseCase;
    }

    @GetMapping("/{role}")
    public DashboardResponse dashboard(@PathVariable("role") String role,
                                       @RequestHeader(value = ROLE_HEADER, required = false) String userRole) {
        DashboardRole requested = DashboardRole.fromPath(role);
        if (requested == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown dashboard role");
        }
        if (!requested.requiredRoleHeader().equals(userRole)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Role not allowed for this dashboard");
        }

        DashboardView view = queryUseCase.getDashboard(requested);
        List<DashboardResponse.Metric> metrics = view.metrics().stream()
                .map(DashboardController::toWire)
                .toList();
        return new DashboardResponse(view.role(), metrics, view.degraded(), view.partialData());
    }

    private static DashboardResponse.Metric toWire(DashboardMetric metric) {
        return new DashboardResponse.Metric(metric.key(), metric.label(), metric.value(), metric.unit());
    }
}
