package com.carbonx.webbff.api;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.carbonx.webbff.application.port.in.DashboardQueryUseCase;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardMetric;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardRole;
import com.carbonx.webbff.application.port.in.DashboardQueryUseCase.DashboardView;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DashboardControllerTest {

    private final DashboardQueryUseCase queryUseCase = mock(DashboardQueryUseCase.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DashboardController(queryUseCase)).build();
    }

    @Test
    void companyRoleCannotReadAdminDashboard() throws Exception {
        mockMvc.perform(get("/api/web/dashboard/admin").header("X-User-Role", "ROLE_COMPANY"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(queryUseCase);
    }

    @Test
    void missingRoleHeaderCannotReadCvaDashboard() throws Exception {
        mockMvc.perform(get("/api/web/dashboard/cva"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(queryUseCase);
    }

    @Test
    void matchingRoleReturnsTheAggregatedPayload() throws Exception {
        when(queryUseCase.getDashboard(DashboardRole.COMPANY)).thenReturn(new DashboardView(
                "company",
                List.of(new DashboardMetric("walletBalance", "Số dư ví", new BigDecimal("12.34"), "USD")),
                List.of("projects"),
                true));

        mockMvc.perform(get("/api/web/dashboard/company").header("X-User-Role", "ROLE_COMPANY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("company"))
                .andExpect(jsonPath("$.metrics[0].key").value("walletBalance"))
                .andExpect(jsonPath("$.metrics[0].unit").value("USD"))
                .andExpect(jsonPath("$.degraded[0]").value("projects"))
                .andExpect(jsonPath("$.partialData").value(true));
    }
}
