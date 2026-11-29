package com.carbonx.registry.api;

import com.carbonx.registry.api.dto.RegistryDtos.IdResponse;
import com.carbonx.registry.api.dto.RegistryDtos.MyCreditSummary;
import com.carbonx.registry.application.port.in.RegistryCommandUseCase;
import com.carbonx.registry.application.port.in.RegistryQueryUseCase;
import com.carbonx.registry.application.port.in.RegistryQueryUseCase.BatchDetailView;
import com.carbonx.registry.application.port.in.RegistryQueryUseCase.BatchLookupQuery;
import com.carbonx.registry.application.port.in.RegistryQueryUseCase.CompanyBatchView;
import com.carbonx.registry.application.port.in.RegistryQueryUseCase.CompanyHoldingsQuery;
import com.carbonx.registry.application.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Compatibility facade over {@link RegistryQueryUseCase} & {@link RegistryCommandUseCase} serving
 * the credit-batch & retirement endpoints expected by the Web SPA.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Registry — Credit Batches & Portfolio")
public class CreditController {

    private final RegistryQueryUseCase registryQueryUseCase;
    private final RegistryCommandUseCase registryCommandUseCase;

    @GetMapping("/credits/batches")
    @PreAuthorize("hasAnyRole('COMPANY','CVA','ADMIN')")
    @Operation(summary = "List all issued credit batches for CVA/Admin/Company inspection")
    public List<BatchDetailView> listAllBatches() {
        return registryQueryUseCase.listAllBatches();
    }

    @GetMapping("/credits/batches/{batchId}")
    @PreAuthorize("hasAnyRole('COMPANY','CVA','ADMIN')")
    @Operation(summary = "Get batch details by batch id")
    public BatchDetailView getBatchById(@PathVariable Long batchId) {
        return registryQueryUseCase.findBatch(new BatchLookupQuery(batchId, null));
    }

    @GetMapping("/credits/preview/{reportId}")
    @PreAuthorize("hasAnyRole('CVA','ADMIN')")
    @Operation(summary = "Lookup issued batch provenance for an approved report")
    public BatchDetailView previewByReport(@PathVariable Long reportId) {
        return registryQueryUseCase.findBatch(new BatchLookupQuery(null, reportId));
    }

    @GetMapping("/my/credits/batches")
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "List credit holdings/batches owned by the current company")
    public List<CompanyBatchView> listMyBatches(@AuthenticationPrincipal AuthenticatedUser principal) {
        return registryQueryUseCase.listCompanyBatches(
                new CompanyHoldingsQuery(PrincipalGuard.require(principal).effectiveCompanyId()));
    }

    @GetMapping("/my/credits")
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "List credit holdings (including retired summary) for the current company")
    public List<MyCreditSummary> listMyCredits(@AuthenticationPrincipal AuthenticatedUser principal) {
        return registryQueryUseCase.listMyCreditSummaries(
                new CompanyHoldingsQuery(PrincipalGuard.require(principal).effectiveCompanyId())).stream()
                .map(MyCreditSummary::from)
                .toList();
    }

    @PostMapping("/my/credits/retire")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "Retire credits by holdingId or batchCode")
    public IdResponse retireFromCompany(@AuthenticationPrincipal AuthenticatedUser principal,
                                        @RequestBody Map<String, Object> body) {
        Long certificateId = registryCommandUseCase.retireFromPayload(
                PrincipalGuard.require(principal).effectiveCompanyId(), body);
        return new IdResponse(certificateId);
    }
}
