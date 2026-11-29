package com.carbonx.trading.application.port.in;

import com.carbonx.common.domain.Money;
import com.carbonx.trading.domain.setting.TradingFeeSetting;

import java.math.BigDecimal;
import java.time.Instant;

public interface TradingCommandUseCase {

    Long createListing(CreateListingCommand command);

    void cancelListing(Long sellerCompanyId, Long listingId);

    Long executeInstantBuyOrderSaga(ExecuteOrderCommand command);

    TradingFeeSetting updateTradingFeeRate(UpdateTradingFeeCommand command);

    /** Backward-compatible overloads for internal callers; new code should use the command records. */
    default Long createListing(Long sellerCompanyId, Long holdingId, long quantity, Money pricePerCredit,
                               Instant expiresAt) {
        return createListing(new CreateListingCommand(sellerCompanyId, sellerCompanyId, holdingId, quantity,
                pricePerCredit, expiresAt));
    }

    default Long createListing(Long sellerCompanyId, Long sellerUserId, Long holdingId, long quantity,
                               Money pricePerCredit, Instant expiresAt) {
        return createListing(new CreateListingCommand(sellerCompanyId, sellerUserId, holdingId, quantity,
                pricePerCredit, expiresAt));
    }

    default Long executeInstantBuyOrderSaga(String idempotencyKey, Long buyerCompanyId, Long buyerUserId,
                                            Long listingId, long quantity) {
        return executeInstantBuyOrderSaga(new ExecuteOrderCommand(idempotencyKey, buyerCompanyId, buyerUserId,
                listingId, quantity));
    }

    default TradingFeeSetting updateTradingFeeRate(Long adminUserId, BigDecimal feeRate) {
        return updateTradingFeeRate(new UpdateTradingFeeCommand(adminUserId, feeRate, null));
    }

    record CreateListingCommand(Long sellerCompanyId, Long sellerUserId, Long holdingId, long quantity,
                                Money pricePerCredit, Instant expiresAt) {
    }

    record ExecuteOrderCommand(String idempotencyKey, Long buyerCompanyId, Long buyerUserId,
                               Long listingId, long quantity) {
    }

    record UpdateTradingFeeCommand(Long adminUserId, BigDecimal feeRate, BigDecimal feePercent) {
    }
}
