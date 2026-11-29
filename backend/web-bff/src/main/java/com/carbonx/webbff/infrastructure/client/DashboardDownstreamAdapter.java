package com.carbonx.webbff.infrastructure.client;

import com.carbonx.webbff.application.port.out.DashboardDownstreamPort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Feign + Resilience4j boundary. A circuit-broken or failed downstream yields an empty Optional —
 * never a substitute amount or batch count — so the query service drops that widget.
 */
@Component
public class DashboardDownstreamAdapter implements DashboardDownstreamPort {

    private static final Logger log = LoggerFactory.getLogger(DashboardDownstreamAdapter.class);

    private static final String MRV = "mrv-service";
    private static final String TRADING = "trading-service";
    private static final String LEDGER = "ledger-service";
    private static final String REGISTRY = "registry-service";

    private final MrvDashboardClient mrvClient;
    private final TradingDashboardClient tradingClient;
    private final LedgerDashboardClient ledgerClient;
    private final RegistryDashboardClient registryClient;

    public DashboardDownstreamAdapter(MrvDashboardClient mrvClient,
                                      TradingDashboardClient tradingClient,
                                      LedgerDashboardClient ledgerClient,
                                      RegistryDashboardClient registryClient) {
        this.mrvClient = mrvClient;
        this.tradingClient = tradingClient;
        this.ledgerClient = ledgerClient;
        this.registryClient = registryClient;
    }

    @Override
    @CircuitBreaker(name = REGISTRY, fallbackMethod = "registryUnavailable")
    public Optional<List<Map<String, Object>>> listCreditBatches() {
        return Optional.ofNullable(registryClient.listCreditBatches());
    }

    @Override
    @CircuitBreaker(name = TRADING, fallbackMethod = "tradingUnavailable")
    public Optional<List<Map<String, Object>>> listMarketplace() {
        return Optional.ofNullable(tradingClient.listMarketplace());
    }

    @Override
    @CircuitBreaker(name = MRV, fallbackMethod = "mrvUnavailable")
    public Optional<List<Map<String, Object>>> listPendingReports() {
        return Optional.ofNullable(mrvClient.listPendingReports());
    }

    @Override
    @CircuitBreaker(name = MRV, fallbackMethod = "mrvUnavailable")
    public Optional<List<Map<String, Object>>> listPendingApplications() {
        return Optional.ofNullable(mrvClient.listPendingApplications());
    }

    @Override
    @CircuitBreaker(name = MRV, fallbackMethod = "mrvUnavailable")
    public Optional<List<Map<String, Object>>> listProjects() {
        return Optional.ofNullable(mrvClient.listProjects());
    }

    @Override
    @CircuitBreaker(name = LEDGER, fallbackMethod = "ledgerUnavailable")
    public Optional<Map<String, Object>> getWallet() {
        return Optional.ofNullable(ledgerClient.getWallet());
    }

    @Override
    @CircuitBreaker(name = LEDGER, fallbackMethod = "ledgerUnavailable")
    public Optional<Map<String, Object>> getPayoutFormula() {
        return Optional.ofNullable(ledgerClient.getPayoutFormula());
    }

    private Optional<List<Map<String, Object>>> mrvUnavailable(Throwable cause) {
        log.warn("mrv-service dashboard widget degraded: {}", cause.getClass().getSimpleName());
        return Optional.empty();
    }

    private Optional<List<Map<String, Object>>> tradingUnavailable(Throwable cause) {
        log.warn("trading-service dashboard widget degraded: {}", cause.getClass().getSimpleName());
        return Optional.empty();
    }

    private Optional<Map<String, Object>> ledgerUnavailable(Throwable cause) {
        log.warn("ledger-service dashboard widget degraded: {}", cause.getClass().getSimpleName());
        return Optional.empty();
    }

    private Optional<List<Map<String, Object>>> registryUnavailable(Throwable cause) {
        log.warn("registry-service dashboard widget degraded: {}", cause.getClass().getSimpleName());
        return Optional.empty();
    }
}
