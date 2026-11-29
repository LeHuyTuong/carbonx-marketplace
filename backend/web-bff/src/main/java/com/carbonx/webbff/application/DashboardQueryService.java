package com.carbonx.webbff.application;

import com.carbonx.webbff.application.port.in.DashboardQueryUseCase;
import com.carbonx.webbff.application.port.out.DashboardDownstreamPort;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Aggregates the dashboard payload from downstream APIs only. A failed read drops its widget and
 * flags partial data; no money or batch count is ever invented by the BFF.
 */
@Service
public class DashboardQueryService implements DashboardQueryUseCase {

    private static final Logger log = LoggerFactory.getLogger(DashboardQueryService.class);

    private final DashboardDownstreamPort downstream;

    public DashboardQueryService(DashboardDownstreamPort downstream) {
        this.downstream = downstream;
    }

    @Override
    public DashboardView getDashboard(DashboardRole role) {
        List<DashboardMetric> metrics = new ArrayList<>();
        List<String> degraded = new ArrayList<>();

        switch (role) {
            case ADMIN -> {
                addListCount(metrics, degraded, "creditBatchCount", "Số lô tín chỉ", "lô",
                        "creditBatches", downstream::listCreditBatches);
                addListCount(metrics, degraded, "orderCount", "Số đơn", "đơn",
                        "orders", downstream::listMarketplace);
                addBalance(metrics, degraded, "walletBalance", "Tổng số dư ví",
                        "walletBalance", downstream::getWallet);
            }
            case CVA -> {
                addListCount(metrics, degraded, "pendingReports", "Báo cáo chờ", "báo cáo",
                        "pendingReports", downstream::listPendingReports);
                addListCount(metrics, degraded, "pendingApplications", "Đơn chờ", "đơn",
                        "pendingApplications", downstream::listPendingApplications);
                addListCount(metrics, degraded, "projects", "Dự án", "dự án",
                        "projects", downstream::listProjects);
            }
            case COMPANY -> {
                addListCount(metrics, degraded, "listings", "Tin đăng", "tin",
                        "listings", downstream::listMarketplace);
                addBalance(metrics, degraded, "walletBalance", "Số dư ví",
                        "walletBalance", downstream::getWallet);
                addListCount(metrics, degraded, "projects", "Dự án", "dự án",
                        "projects", downstream::listProjects);
                addAmount(metrics, degraded, "payoutUnitPrice", "Đơn giá payout", "USD/tín chỉ",
                        "payoutUnitPrice", downstream::getPayoutFormula,
                        "unitPricePerCredit", "unitPrice");
            }
        }

        return new DashboardView(role.path(), List.copyOf(metrics), List.copyOf(degraded),
                !degraded.isEmpty());
    }

    private void addListCount(List<DashboardMetric> metrics, List<String> degraded,
                              String key, String label, String unit, String widget,
                              Supplier<Optional<List<Map<String, Object>>>> source) {
        Optional<List<Map<String, Object>>> payload = call(source, widget, degraded);
        if (payload.isEmpty()) {
            return;
        }
        metrics.add(new DashboardMetric(key, label, (long) payload.get().size(), unit));
    }

    private void addBalance(List<DashboardMetric> metrics, List<String> degraded,
                            String key, String label, String widget,
                            Supplier<Optional<Map<String, Object>>> source) {
        Optional<Map<String, Object>> payload = call(source, widget, degraded);
        if (payload.isEmpty()) {
            return;
        }
        BigDecimal balance = amountFrom(payload.get(), "balance", "availableBalance", "amount");
        if (balance == null) {
            degraded.add(widget);
            return;
        }
        metrics.add(new DashboardMetric(key, label, balance, "USD"));
    }

    private void addAmount(List<DashboardMetric> metrics, List<String> degraded,
                           String key, String label, String unit, String widget,
                           Supplier<Optional<Map<String, Object>>> source, String... fields) {
        Optional<Map<String, Object>> payload = call(source, widget, degraded);
        if (payload.isEmpty()) {
            return;
        }
        BigDecimal value = amountFrom(payload.get(), fields);
        if (value == null) {
            degraded.add(widget);
            return;
        }
        metrics.add(new DashboardMetric(key, label, value, unit));
    }

    private <T> Optional<T> call(Supplier<Optional<T>> source, String widget, List<String> degraded) {
        try {
            Optional<T> result = source.get();
            if (result == null || result.isEmpty()) {
                degraded.add(widget);
                return Optional.empty();
            }
            return result;
        } catch (RuntimeException ex) {
            log.warn("Dashboard widget {} degraded: {}", widget, ex.getClass().getSimpleName());
            degraded.add(widget);
            return Optional.empty();
        }
    }

    private static BigDecimal amountFrom(Map<String, Object> payload, String... fields) {
        Object source = payload.get("data") instanceof Map<?, ?> nested ? nested : payload;
        if (!(source instanceof Map<?, ?> map)) {
            return null;
        }
        for (String field : fields) {
            Object raw = map.get(field);
            if (raw instanceof Number number) {
                return new BigDecimal(number.toString());
            }
            if (raw instanceof String text && !text.isBlank()) {
                try {
                    return new BigDecimal(text.trim());
                } catch (NumberFormatException ignored) {
                    // Try the next field; never substitute a made-up amount.
                }
            }
        }
        return null;
    }
}
