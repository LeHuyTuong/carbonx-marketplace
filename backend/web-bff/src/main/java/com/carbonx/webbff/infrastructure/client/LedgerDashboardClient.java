package com.carbonx.webbff.infrastructure.client;

import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** Read-only ledger endpoints listed in the web-visible implementation contract. */
@FeignClient(name = "ledger-service", url = "${carbonx.clients.ledger.base-url:}", path = "/api/v1")
public interface LedgerDashboardClient {

    @GetMapping("/wallet")
    Map<String, Object> getWallet();

    @GetMapping("/companies/payout-formula")
    Map<String, Object> getPayoutFormula();
}
