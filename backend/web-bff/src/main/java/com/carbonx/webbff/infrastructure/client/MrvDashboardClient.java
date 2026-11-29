package com.carbonx.webbff.infrastructure.client;

import java.util.List;
import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** Read-only MRV endpoints listed in the web-visible implementation contract. */
@FeignClient(name = "mrv-service", url = "${carbonx.clients.mrv.base-url:}", path = "/api/v1")
public interface MrvDashboardClient {

    @GetMapping("/projects")
    List<Map<String, Object>> listProjects();

    @GetMapping("/reports/pending-cva")
    List<Map<String, Object>> listPendingReports();

    @GetMapping("/reports/list")
    List<Map<String, Object>> listReports();

    @GetMapping("/project-applications/pending-cva")
    List<Map<String, Object>> listPendingApplications();
}
