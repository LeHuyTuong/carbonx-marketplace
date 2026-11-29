package com.carbonx.webbff.infrastructure.client;

import java.util.List;
import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** Read-only registry endpoint listed in the web-visible implementation contract. */
@FeignClient(name = "registry-service", url = "${carbonx.clients.registry.base-url:}", path = "/api/v1")
public interface RegistryDashboardClient {

    @GetMapping("/credits/batches")
    List<Map<String, Object>> listCreditBatches();
}
