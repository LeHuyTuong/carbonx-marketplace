package com.carbonx.registry.application.port.in;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface RegistryQueryUseCase {

    List<HoldingView> listCompanyHoldings(CompanyHoldingsQuery query);

    List<MovementView> listHoldingMovements(HoldingMovementsQuery query);

    BatchProvenanceView getBatchBySourceReportId(Long sourceReportId);

    List<BatchDetailView> listAllBatches();

    List<CompanyBatchView> listCompanyBatches(CompanyHoldingsQuery query);

    /** Detail/preview lookups live on the query side so no controller filters a full table itself. */
    BatchDetailView findBatch(BatchLookupQuery query);

    List<MyCreditSummaryView> listMyCreditSummaries(CompanyHoldingsQuery query);

    Long findHoldingIdByBatchCode(BatchCodeLookupQuery query);

    /** Compatibility overloads for internal callers; new code uses the criteria records. */
    default List<HoldingView> listCompanyHoldings(Long companyId) {
        return listCompanyHoldings(new CompanyHoldingsQuery(companyId));
    }

    default List<MovementView> listHoldingMovements(Long companyId, Long holdingId) {
        return listHoldingMovements(new HoldingMovementsQuery(companyId, holdingId));
    }

    default List<CompanyBatchView> listCompanyBatches(Long companyId) {
        return listCompanyBatches(new CompanyHoldingsQuery(companyId));
    }

    record CompanyHoldingsQuery(Long companyId) {
    }

    record HoldingMovementsQuery(Long companyId, Long holdingId) {
    }

    record BatchLookupQuery(Long batchId, Long reportId) {
    }

    record BatchCodeLookupQuery(Long companyId, String batchCode) {
    }

    record HoldingView(Long holdingId, Long batchId, String batchCode, String projectTitle, long availableQty, long lockedQty, long retiredQty, String serialRange) {}
    record MovementView(Long id, String movementType, long quantity, String serialRange, String referenceId, Instant createdAt) {}
    record BatchProvenanceView(Long batchId, String batchCode, Long sourceReportId, String serialRange, long totalIssuedQty) {}
    record BatchDetailView(Long id, String batchCode, Long reportId, Long projectId, String projectTitle, Long issuerCompanyId, int vintageYear, long creditsCount, BigDecimal totalTco2e, BigDecimal residualTco2e, long serialFrom, long serialTo, String status, Instant issuedAt, Instant expiresAt) {}
    record CompanyBatchView(Long id, Long holdingId, String batchCode, Long projectId, String projectTitle, int vintageYear, long creditsCount, long availableQty, long lockedQty, long retiredQty, BigDecimal totalTco2e, BigDecimal residualTco2e, long serialFrom, long serialTo, String status, Instant issuedAt, Instant expiresAt) {}
    record MyCreditSummaryView(Long id, String creditCode, String name, long carbonCredit,
                               String status, Instant issuedAt) {
    }
}
