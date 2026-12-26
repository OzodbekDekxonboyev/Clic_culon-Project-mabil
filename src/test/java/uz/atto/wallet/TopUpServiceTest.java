package uz.atto.wallet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uz.atto.common.error.BusinessConflictException;
import uz.atto.common.error.BusinessRuleException;
import uz.atto.transaction.TransactionRecord;
import uz.atto.transaction.TransactionRepository;
import uz.atto.transaction.dto.TransactionSummary;
import uz.atto.wallet.dto.TopUpRequest;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TopUpServiceTest {
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String IDEMPOTENCY_KEY = "top-up-key-1";

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private TransactionRepository transactionRepository;

    private TopUpService topUpService;

    @BeforeEach
    void setUp() {
        topUpService = new TopUpService(walletRepository, transactionRepository);
    }

    @Test
    void topUpCreditsWalletAndCreatesTestTransaction() {
        Wallet wallet = new Wallet(USER_ID);
        when(walletRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(wallet));
        when(transactionRepository.findByUserIdAndIdempotencyKey(USER_ID, IDEMPOTENCY_KEY)).thenReturn(Optional.empty());
        when(transactionRepository.saveAndFlush(any(TransactionRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionSummary result = topUpService.topUp(USER_ID, IDEMPOTENCY_KEY, new TopUpRequest("10000"));

        assertThat(wallet.getBalance()).isEqualByComparingTo("10000.00");
        assertThat(result.type()).isEqualTo("TOP_UP");
        assertThat(result.status()).isEqualTo("SUCCESS");
        assertThat(result.balanceBefore()).isEqualTo("0.00");
        assertThat(result.balanceAfter()).isEqualTo("10000.00");
        assertThat(result.mode()).isEqualTo("TEST");
    }

    @Test
    void replayWithSameKeyReturnsOriginalTransactionWithoutSecondCredit() {
        Wallet wallet = new Wallet(USER_ID);
        when(walletRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(wallet));
        when(transactionRepository.findByUserIdAndIdempotencyKey(USER_ID, IDEMPOTENCY_KEY))
                .thenReturn(Optional.empty())
                .thenAnswer(invocation -> {
                    ArgumentCaptor<TransactionRecord> captor = ArgumentCaptor.forClass(TransactionRecord.class);
                    verify(transactionRepository).saveAndFlush(captor.capture());
                    return Optional.of(captor.getValue());
                });
        when(transactionRepository.saveAndFlush(any(TransactionRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionSummary original = topUpService.topUp(USER_ID, IDEMPOTENCY_KEY, new TopUpRequest("10000"));
        TransactionSummary replay = topUpService.topUp(USER_ID, IDEMPOTENCY_KEY, new TopUpRequest("10000"));

        assertThat(replay.id()).isEqualTo(original.id());
        assertThat(wallet.getBalance()).isEqualByComparingTo("10000.00");
        verify(transactionRepository).saveAndFlush(any(TransactionRecord.class));
    }

    @Test
    void rejectsReusingIdempotencyKeyForDifferentAmount() {
        Wallet wallet = new Wallet(USER_ID);
        when(walletRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(wallet));
        when(transactionRepository.findByUserIdAndIdempotencyKey(USER_ID, IDEMPOTENCY_KEY))
                .thenReturn(Optional.empty())
                .thenAnswer(invocation -> {
                    ArgumentCaptor<TransactionRecord> captor = ArgumentCaptor.forClass(TransactionRecord.class);
                    verify(transactionRepository).saveAndFlush(captor.capture());
                    return Optional.of(captor.getValue());
                });
        when(transactionRepository.saveAndFlush(any(TransactionRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        topUpService.topUp(USER_ID, IDEMPOTENCY_KEY, new TopUpRequest("10000"));

        assertThatThrownBy(() -> topUpService.topUp(USER_ID, IDEMPOTENCY_KEY, new TopUpRequest("20000")))
                .isInstanceOf(BusinessConflictException.class);
        assertThat(wallet.getBalance()).isEqualByComparingTo("10000.00");
    }

    @Test
    void rejectsZeroAmountWithoutLoadingWallet() {
        assertThatThrownBy(() -> topUpService.topUp(USER_ID, IDEMPOTENCY_KEY, new TopUpRequest("0")))
                .isInstanceOf(BusinessRuleException.class);
        verify(walletRepository, never()).findByUserIdForUpdate(any());
    }
}