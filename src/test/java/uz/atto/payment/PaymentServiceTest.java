package uz.atto.payment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uz.atto.card.CardType;
import uz.atto.card.TransportCard;
import uz.atto.card.TransportCardRepository;
import uz.atto.common.error.BusinessRuleException;
import uz.atto.payment.dto.PaymentRequest;
import uz.atto.tariff.Tariff;
import uz.atto.tariff.TariffRepository;
import uz.atto.tariff.TariffStatus;
import uz.atto.terminal.Terminal;
import uz.atto.terminal.TerminalMode;
import uz.atto.terminal.TerminalRepository;
import uz.atto.terminal.TerminalStatus;
import uz.atto.terminal.TransportType;
import uz.atto.transaction.TransactionRecord;
import uz.atto.transaction.TransactionRepository;
import uz.atto.wallet.Wallet;
import uz.atto.wallet.WalletRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID CARD_ID = UUID.randomUUID();
    private static final UUID TERMINAL_ID = UUID.randomUUID();
    private static final String KEY = "payment-key";

    @Mock private WalletRepository walletRepository;
    @Mock private TransportCardRepository cardRepository;
    @Mock private TerminalRepository terminalRepository;
    @Mock private TariffRepository tariffRepository;
    @Mock private TransactionRepository transactionRepository;

    private PaymentService service;

    @BeforeEach
    void setUp() {
        service = new PaymentService(walletRepository, cardRepository, terminalRepository, tariffRepository, transactionRepository);
    }

    @Test
    void paymentUsesTariffAndDebitsWallet() {
        Wallet wallet = wallet("5000");
        setupPayment(wallet, false, TerminalMode.TEST);
        when(transactionRepository.findByUserIdAndIdempotencyKey(USER_ID, KEY)).thenReturn(Optional.empty());
        when(transactionRepository.saveAndFlush(any(TransactionRecord.class))).thenAnswer(call -> call.getArgument(0));

        var result = service.pay(USER_ID, KEY, new PaymentRequest(CARD_ID, TERMINAL_ID));

        assertThat(wallet.getBalance()).isEqualByComparingTo("2500.00");
        assertThat(result.transaction().type()).isEqualTo("TRANSPORT_PAYMENT");
        assertThat(result.transaction().amount()).isEqualTo("2500.00");
        assertThat(result.transaction().mode()).isEqualTo("TEST");
        assertThat(result.wallet().balance()).isEqualTo("2500.00");
    }

    @Test
    void duplicatePaymentDoesNotDebitTwice() {
        Wallet wallet = wallet("5000");
        setupPayment(wallet, false, TerminalMode.TEST);
        AtomicReference<TransactionRecord> saved = new AtomicReference<>();
        when(transactionRepository.findByUserIdAndIdempotencyKey(USER_ID, KEY))
                .thenAnswer(call -> Optional.ofNullable(saved.get()));
        when(transactionRepository.saveAndFlush(any(TransactionRecord.class))).thenAnswer(call -> {
            TransactionRecord record = call.getArgument(0);
            saved.set(record);
            return record;
        });

        var first = service.pay(USER_ID, KEY, new PaymentRequest(CARD_ID, TERMINAL_ID));
        var replay = service.pay(USER_ID, KEY, new PaymentRequest(CARD_ID, TERMINAL_ID));

        assertThat(replay.transaction().id()).isEqualTo(first.transaction().id());
        assertThat(wallet.getBalance()).isEqualByComparingTo("2500.00");
        verify(transactionRepository).saveAndFlush(any(TransactionRecord.class));
    }

    @Test
    void blockedCardIsRejectedWithoutDebit() {
        Wallet wallet = wallet("1000");
        setupPayment(wallet, true, TerminalMode.TEST);
        when(transactionRepository.findByUserIdAndIdempotencyKey(USER_ID, KEY)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.pay(USER_ID, KEY, new PaymentRequest(CARD_ID, TERMINAL_ID)))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(wallet.getBalance()).isEqualByComparingTo("1000.00");
        verify(transactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void insufficientBalanceIsRejectedWithoutDebit() {
        Wallet wallet = wallet("1000");
        setupPayment(wallet, false, TerminalMode.TEST);
        when(transactionRepository.findByUserIdAndIdempotencyKey(USER_ID, KEY)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.pay(USER_ID, KEY, new PaymentRequest(CARD_ID, TERMINAL_ID)))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(wallet.getBalance()).isEqualByComparingTo("1000.00");
        verify(transactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void productionTerminalCannotRunInTestMvp() {
        Wallet wallet = wallet("5000");
        setupPayment(wallet, false, TerminalMode.PRODUCTION);
        when(transactionRepository.findByUserIdAndIdempotencyKey(USER_ID, KEY)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.pay(USER_ID, KEY, new PaymentRequest(CARD_ID, TERMINAL_ID)))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(wallet.getBalance()).isEqualByComparingTo("5000.00");
        verify(transactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void inactiveTerminalIsRejectedWithoutDebit() {
        Wallet wallet = wallet("5000");
        setupPayment(wallet, false, TerminalMode.TEST, TerminalStatus.INACTIVE);
        when(transactionRepository.findByUserIdAndIdempotencyKey(USER_ID, KEY)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.pay(USER_ID, KEY, new PaymentRequest(CARD_ID, TERMINAL_ID)))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(wallet.getBalance()).isEqualByComparingTo("5000.00");
        verify(transactionRepository, never()).saveAndFlush(any());
    }

    private void setupPayment(Wallet wallet, boolean blocked, TerminalMode mode) {
        setupPayment(wallet, blocked, mode, TerminalStatus.ACTIVE);
    }

    private void setupPayment(Wallet wallet, boolean blocked, TerminalMode mode, TerminalStatus status) {
        TransportCard card = new TransportCard(USER_ID, "fingerprint", "1234", CardType.MAIN);
        Terminal terminal = new Terminal("TEST-CODE", "Test terminal", TransportType.BUS, status, mode);
        setId(card, CARD_ID);
        setId(terminal, TERMINAL_ID);
        if (blocked) card.block();
        Tariff tariff = new Tariff("Test tariff", TransportType.BUS, new BigDecimal("2500"),
                Instant.parse("2020-01-01T00:00:00Z"), TariffStatus.ACTIVE);
        when(walletRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(wallet));
        when(cardRepository.findByIdAndUserId(CARD_ID, USER_ID)).thenReturn(Optional.of(card));
        if (!blocked) {
            when(terminalRepository.findById(TERMINAL_ID)).thenReturn(Optional.of(terminal));
        }
        if (!blocked && status == TerminalStatus.ACTIVE && mode == TerminalMode.TEST) {
            when(tariffRepository.findCurrent(eq(TransportType.BUS), eq(TariffStatus.ACTIVE), any(Instant.class), any()))
                    .thenReturn(List.of(tariff));
        }
    }

    private Wallet wallet(String amount) {
        Wallet wallet = new Wallet(USER_ID);
        wallet.credit(new BigDecimal(amount));
        return wallet;
    }

    private void setId(Object entity, UUID id) {
        try {
            var field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}