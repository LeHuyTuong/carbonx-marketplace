package com.carbonx.webbff.infrastructure.client;

import java.util.List;
import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** Read-only trading marketplace endpoint listed in the web-visible implementation contract. */
@FeignClient(name = "trading-service", url = "${carbonx.clients.trading.base-url:}", path = "/api/v1")
public interface TradingDashboardClient {

    @GetMapping("/marketplace")
    List<Map<String, Object>> listMarketplace();
}
