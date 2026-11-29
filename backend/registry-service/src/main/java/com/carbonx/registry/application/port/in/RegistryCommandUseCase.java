package com.carbonx.registry.application.port.in;

import com.carbonx.common.events.IntegrationEvents.EmissionReportApprovedEvent;

import java.util.Map;

/** Solves 100 issued -> lock 80 -> transfer 80 to buyer holding, keep 20 in seller holding for retirement. */
public interface RegistryCommandUseCase {

    Long issueBatchFromApprovedReport(EmissionReportApprovedEvent event);

    LockResult lockHoldingCredits(LockCreditsCommand command);

    void compensateReleaseLockedCredits(ReleaseLockedCreditsCommand command);

    TransferResult transferLockedCredits(TransferCreditsCommand command);

    void compensateTransfer(ReverseTransferCommand command);

    Long retireCredits(RetireCreditsCommand command);

    /** Parses the frontend's flat/nested retirement payload and resolves batchCode on the write side. */
    Long retireFromPayload(Long companyId, Map<String, Object> body);

    /** Compatibility overloads for existing internal callers; new code uses the command records. */
    default LockResult lockHoldingCredits(String idempotencyKey, Long holdingId, Long sellerCompanyId,
                                          long quantity, String listingRef) {
        return lockHoldingCredits(new LockCreditsCommand(idempotencyKey, holdingId, sellerCompanyId,
                quantity, listingRef));
    }

    default void compensateReleaseLockedCredits(String idempotencyKey, Long holdingId, long quantity, String reason) {
        compensateReleaseLockedCredits(new ReleaseLockedCreditsCommand(idempotencyKey, holdingId, quantity, reason));
    }

    default TransferResult transferLockedCredits(String idempotencyKey, Long sellerHoldingId, Long buyerCompanyId,
                                                  long quantity, String orderRef) {
        return transferLockedCredits(new TransferCreditsCommand(idempotencyKey, sellerHoldingId, buyerCompanyId,
                quantity, orderRef));
    }

    default void compensateTransfer(String idempotencyKey, Long sellerHoldingId, Long buyerCompanyId,
                                    long quantity, long serialStart) {
        compensateTransfer(new ReverseTransferCommand(idempotencyKey, sellerHoldingId, buyerCompanyId,
                quantity, serialStart));
    }

    default Long retireCredits(Long companyId, Long holdingId, long quantity, String beneficiaryName, String reason) {
        return retireCredits(new RetireCreditsCommand(companyId, holdingId, null, quantity, beneficiaryName, reason));
    }

    record LockCreditsCommand(String idempotencyKey, Long holdingId, Long sellerCompanyId,
                              long quantity, String listingRef) {
    }

    record ReleaseLockedCreditsCommand(String idempotencyKey, Long holdingId, long quantity, String reason) {
    }

    record TransferCreditsCommand(String idempotencyKey, Long sellerHoldingId, Long buyerCompanyId,
                                  long quantity, String orderRef) {
    }

    record ReverseTransferCommand(String idempotencyKey, Long sellerHoldingId, Long buyerCompanyId,
                                  long quantity, long serialStart) {
    }

    record RetireCreditsCommand(Long companyId, Long holdingId, String batchCode, long quantity,
                                String beneficiaryName, String reason) {
        public static RetireCreditsCommand fromPayload(Long companyId, Map<String, Object> body) {
            Map<String, Object> payload = body == null || !(body.get("data") instanceof Map<?, ?> nested)
                    ? (body == null ? Map.of() : body)
                    : cast(nested);
            Long holdingId = asLong(payload.get("holdingId"));
            String batchCode = payload.get("batchCode") instanceof String s ? s.trim() : null;
            Long quantity = asLong(payload.get("quantity"));
            String beneficiary = payload.get("beneficiaryName") instanceof String s && !s.isBlank()
                    ? s.trim() : "Company Self-Retirement";
            String reason = payload.get("reason") instanceof String s && !s.isBlank()
                    ? s.trim() : "Carbon offset retirement";
            return new RetireCreditsCommand(companyId, holdingId, batchCode,
                    quantity == null ? 0L : quantity, beneficiary, reason);
        }

        @SuppressWarnings("unchecked")
        private static Map<String, Object> cast(Map<?, ?> nested) {
            return (Map<String, Object>) nested;
        }

        private static Long asLong(Object raw) {
            if (raw instanceof Number n) {
                return n.longValue();
            }
            if (raw instanceof String s && !s.isBlank()) {
                try {
                    return Long.parseLong(s.trim());
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
            return null;
        }
    }

    record LockResult(Long holdingId, Long batchId, String batchCode, String projectTitle, long lockedQty) {}
    record TransferResult(Long buyerHoldingId, Long batchId, long serialStart, long serialEnd) {}
}
