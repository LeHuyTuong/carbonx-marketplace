package com.carbonx.webbff.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Outbound port for dashboard reads. An empty Optional means the downstream call failed or was
 * circuit-broken: the caller must drop that widget and mark the payload as partial. No fallback
 * value (least of all a fabricated zero) is produced here.
 */
public interface DashboardDownstreamPort {

    Optional<List<Map<String, Object>>> listCreditBatches();

    Optional<List<Map<String, Object>>> listMarketplace();

    Optional<List<Map<String, Object>>> listPendingReports();

    Optional<List<Map<String, Object>>> listPendingApplications();

    Optional<List<Map<String, Object>>> listProjects();

    Optional<Map<String, Object>> getWallet();

    Optional<Map<String, Object>> getPayoutFormula();
}
