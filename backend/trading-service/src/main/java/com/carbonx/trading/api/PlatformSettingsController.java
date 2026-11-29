package com.carbonx.trading.api;

import com.carbonx.trading.api.dto.TradingFeeDtos.TradingFeeResponse;
import com.carbonx.trading.api.dto.TradingFeeDtos.UpdateTradingFeeRequest;
import com.carbonx.trading.application.port.in.TradingCommandUseCase;
import com.carbonx.trading.application.port.in.TradingCommandUseCase.UpdateTradingFeeCommand;
import com.carbonx.trading.application.port.in.TradingQueryUseCase;
import com.carbonx.trading.application.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the public read-only platform transaction fee rate and the ADMIN-only endpoint to
 * update it at runtime without redeploying services.
 */
@RestController
@RequestMapping("/api/v1/trading/settings")
@RequiredArgsConstructor
@Tag(name = "Trading — Platform Settings")
public class PlatformSettingsController {

    private final TradingCommandUseCase tradingCommandUseCase;
    private final TradingQueryUseCase tradingQueryUseCase;

    @GetMapping("/fee")
    @Operation(summary = "Read the active platform transaction fee rate (public)")
    public TradingFeeResponse getFeeSetting() {
        return TradingFeeResponse.from(tradingQueryUseCase.getTradingFeeSetting());
    }

    @PutMapping("/fee")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update the platform transaction fee rate (ADMIN only)")
    public TradingFeeResponse updateFeeSetting(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody UpdateTradingFeeRequest request) {
        AuthenticatedUser admin = PrincipalGuard.require(principal);
        return TradingFeeResponse.from(tradingCommandUseCase.updateTradingFeeRate(
                new UpdateTradingFeeCommand(admin.userId(), request.feeRate(), request.feePercent())));
    }
}
