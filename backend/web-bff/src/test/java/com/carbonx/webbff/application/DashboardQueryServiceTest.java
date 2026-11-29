package com.carbonx.webbff.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardMetric;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardRole;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardView;
import com.carbonx.webbff.application.port.out.DashboardDownstreamPort;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardQueryServiceTest {

    @Mock
    private DashboardDownstreamPort downstream;

    @InjectMocks
    private DashboardQueryService service;

    @Test
    void failedWalletReadDropsTheMoneyMetricAndMarksPartialData() {
        when(downstream.listCreditBatches()).thenReturn(Optional.of(List.of(Map.of("id", 1))));
        when(downstream.listMarketplace()).thenReturn(Optional.of(List.of(Map.of("id", 1))));
        when(downstream.getWallet()).thenReturn(Optional.empty());

        DashboardView view = service.getDashboard(DashboardRole.ADMIN);

        assertThat(view.partialData()).isTrue();
        assertThat(view.degraded()).contains("walletBalance");
        assertThat(view.metrics()).extracting(DashboardMetric::key).doesNotContain("walletBalance");
        assertThat(view.metrics()).extracting(DashboardMetric::value).doesNotContain(BigDecimal.ZERO);
    }

    @Test
    void amountsAndCountsComeFromDownstreamPayloadsOnly() {
        when(downstream.listCreditBatches()).thenReturn(Optional.of(List.of(Map.of("id", 1), Map.of("id", 2))));
        when(downstream.listMarketplace()).thenReturn(Optional.of(List.of(Map.of("id", 1))));
        when(downstream.getWallet())
                .thenReturn(Optional.of(Map.of("balance", new BigDecimal("1234.56"))));

        DashboardView view = service.getDashboard(DashboardRole.ADMIN);

        assertThat(view.partialData()).isFalse();
        assertThat(view.degraded()).isEmpty();
        assertThat(metricValue(view, "creditBatchCount")).isEqualTo(2L);
        assertThat(metricValue(view, "orderCount")).isEqualTo(1L);
        assertThat(metricValue(view, "walletBalance")).isEqualTo(new BigDecimal("1234.56"));
    }

    private static Object metricValue(DashboardView view, String key) {
        return view.metrics().stream()
                .filter(metric -> metric.key().equals(key))
                .findFirst()
                .orElseThrow()
                .value();
    }
}
