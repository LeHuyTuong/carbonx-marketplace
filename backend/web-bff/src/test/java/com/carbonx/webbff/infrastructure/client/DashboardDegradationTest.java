package com.carbonx.webbff.infrastructure.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.carbonx.webbff.application.DashboardQueryService;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardMetric;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardRole;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardView;
import com.carbonx.webbff.application.port.out.DashboardDownstreamPort;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.spring6.circuitbreaker.configure.CircuitBreakerAspect;
import io.github.resilience4j.spring6.circuitbreaker.configure.CircuitBreakerConfigurationProperties;
import io.github.resilience4j.spring6.fallback.FallbackDecorators;
import io.github.resilience4j.spring6.fallback.FallbackExecutor;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

/** Simulates a ledger timeout through the real @CircuitBreaker + fallbackMethod wiring. */
class DashboardDegradationTest {

    @Test
    void ledgerTimeoutYieldsPartialDataWithoutAnyMoneyMetric() {
        MrvDashboardClient mrvClient = mock(MrvDashboardClient.class);
        TradingDashboardClient tradingClient = mock(TradingDashboardClient.class);
        LedgerDashboardClient ledgerClient = mock(LedgerDashboardClient.class);
        RegistryDashboardClient registryClient = mock(RegistryDashboardClient.class);

        when(mrvClient.listProjects()).thenReturn(List.of(Map.of("id", 1)));
        when(tradingClient.listMarketplace()).thenReturn(List.of(Map.of("id", 1)));
        when(registryClient.listCreditBatches()).thenReturn(List.of(Map.of("id", 1)));
        when(ledgerClient.getWallet()).thenThrow(new IllegalStateException("simulated downstream timeout"));

        DashboardDownstreamAdapter adapter =
                new DashboardDownstreamAdapter(mrvClient, tradingClient, ledgerClient, registryClient);
        DashboardDownstreamPort guarded = withCircuitBreaker(adapter);

        DashboardView view = new DashboardQueryService(guarded).getDashboard(DashboardRole.ADMIN);

        assertThat(guarded.getWallet()).isEmpty();
        assertThat(view.partialData()).isTrue();
        assertThat(view.degraded()).contains("walletBalance");
        assertThat(view.metrics()).extracting(DashboardMetric::key).doesNotContain("walletBalance");
        assertThat(view.metrics()).extracting(DashboardMetric::value).doesNotContain(BigDecimal.ZERO);
    }

    /** Wraps the adapter with the same Resilience4j aspect the Spring context installs. */
    private static DashboardDownstreamPort withCircuitBreaker(DashboardDownstreamAdapter adapter) {
        CircuitBreakerAspect aspect = new CircuitBreakerAspect(
                new CircuitBreakerConfigurationProperties(),
                CircuitBreakerRegistry.of(CircuitBreakerConfig.ofDefaults()),
                List.of(),
                new FallbackExecutor((method, args, expression) -> expression,
                        new FallbackDecorators(List.of())),
                (method, args, expression) -> expression);
        AspectJProxyFactory factory = new AspectJProxyFactory(adapter);
        factory.setProxyTargetClass(true);
        factory.addAspect(aspect);
        return factory.getProxy();
    }
}
