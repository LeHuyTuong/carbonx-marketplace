package com.carbonx.ledger.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Company-facing payout formula read by the Web SPA dashboard and payout page.
 * No price is hard-coded as a business rule: values stay unset until a formula is configured.
 */
@RestController
@RequestMapping("/api/v1/companies")
@Tag(name = "Ledger — Company payout formula")
public class CompanyPayoutFormulaController {

    @GetMapping("/payout-formula")
    @Operation(summary = "Read the active payout formula (empty when not configured)")
    public Map<String, Object> getPayoutFormula() {
        return Map.of(
                "pricingMode", "NOT_CONFIGURED",
                "unitPrice", 0,
                "unitPricePerCredit", 0,
                "unitPricePerKwh", 0,
                "minPayout", 0);
    }
}
