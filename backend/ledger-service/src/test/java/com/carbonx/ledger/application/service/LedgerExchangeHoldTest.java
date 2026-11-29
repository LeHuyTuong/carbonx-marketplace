package com.carbonx.ledger.application.service;

import com.carbonx.common.domain.Money;
import com.carbonx.ledger.application.port.out.PaymentDetailsRepositoryPort;
import com.carbonx.ledger.application.port.out.ProfitDistributionRepositoryPort;
import com.carbonx.ledger.application.port.out.WalletRepositoryPort;
import com.carbonx.ledger.application.port.out.WalletTransactionRepositoryPort;
import com.carbonx.ledger.application.port.out.WithdrawalRepositoryPort;
import com.carbonx.ledger.domain.wallet.TransactionType;
import com.carbonx.ledger.domain.wallet.Wallet;
import com.carbonx.ledger.domain.wallet.WalletTransaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LedgerExchangeHoldTest {

    @Mock private WalletRepositoryPort walletRepository;
    @Mock private WalletTransactionRepositoryPort txRepository;
    @Mock private PaymentDetailsRepositoryPort paymentDetailsRepository;
    @Mock private WithdrawalRepositoryPort withdrawalRepository;
    @Mock private ProfitDistributionRepositoryPort distributionRepository;

    private LedgerCommandService service;

    @BeforeEach
    void setUp() {
        service = new LedgerCommandService(walletRepository, txRepository, paymentDetailsRepository,
                withdrawalRepository, distributionRepository);
    }

    @Test
    void holdDebitsWalletAndRecordsImmutableTransaction() {
        Wallet wallet = Wallet.createForUser(7L).credit(new BigDecimal("100.00"));
        when(walletRepository.findByUserIdForUpdate(7L)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.holdForExchange("hold-1", 7L, Money.of(new BigDecimal("20.00")), "EX-1");

        ArgumentCaptor<WalletTransaction> captor = ArgumentCaptor.forClass(WalletTransaction.class);
        verify(txRepository).save(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(TransactionType.EXCHANGE_HOLD);
        assertThat(captor.getValue().amount()).isEqualByComparingTo("20.00");
        assertThat(captor.getValue().idempotencyKey()).isEqualTo("hold-1");
        verify(walletRepository).save(any());
    }

    @Test
    void repeatedHoldWithSameKeyIsIdempotent() {
        when(txRepository.findByIdempotencyKey("hold-1"))
                .thenReturn(Optional.of(WalletTransaction.record(
                        Wallet.createForUser(7L), TransactionType.EXCHANGE_HOLD,
                        new BigDecimal("20.00"), 1L, "hold-1", "hold")));

        service.holdForExchange("hold-1", 7L, Money.of(new BigDecimal("20.00")), "EX-1");

        verify(walletRepository, never()).save(any());
        verify(txRepository, never()).save(any());
    }

    @Test
    void releaseCreditsWalletBack() {
        Wallet wallet = Wallet.createForUser(7L).credit(new BigDecimal("100.00"));
        when(walletRepository.findByUserIdForUpdate(7L)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.releaseExchangeHold("hold-1", 7L, Money.of(new BigDecimal("20.00")), "EX-1");

        ArgumentCaptor<WalletTransaction> captor = ArgumentCaptor.forClass(WalletTransaction.class);
        verify(txRepository).save(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(TransactionType.EXCHANGE_RELEASE);
        assertThat(captor.getValue().amount()).isEqualByComparingTo("20.00");
    }
}
