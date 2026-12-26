package uz.atto.payment;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.atto.card.CardStatus;
import uz.atto.card.TransportCard;
import uz.atto.card.TransportCardRepository;
import uz.atto.common.error.BusinessConflictException;
import uz.atto.common.error.BusinessRuleException;
import uz.atto.common.error.ResourceNotFoundException;
import uz.atto.payment.dto.PaymentRequest;
import uz.atto.payment.dto.PaymentResponse;
import uz.atto.tariff.Tariff;
import uz.atto.tariff.TariffRepository;
import uz.atto.tariff.TariffStatus;
import uz.atto.terminal.Terminal;
import uz.atto.terminal.TerminalRepository;
import uz.atto.terminal.TerminalMode;
import uz.atto.terminal.TerminalStatus;
import uz.atto.transaction.TransactionRecord;
import uz.atto.transaction.TransactionRepository;
import uz.atto.transaction.dto.TransactionSummary;
import uz.atto.wallet.Wallet;
import uz.atto.wallet.WalletRepository;
import uz.atto.wallet.dto.WalletSummary;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class PaymentService {
    private final WalletRepository walletRepository;
    private final TransportCardRepository cardRepository;
    private final TerminalRepository terminalRepository;
    private final TariffRepository tariffRepository;
    private final TransactionRepository transactionRepository;

    public PaymentService(
            WalletRepository walletRepository,
            TransportCardRepository cardRepository,
            TerminalRepository terminalRepository,
            TariffRepository tariffRepository,
            TransactionRepository transactionRepository
    ) {
        this.walletRepository = walletRepository;
        this.cardRepository = cardRepository;
        this.terminalRepository = terminalRepository;
        this.tariffRepository = tariffRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public PaymentResponse pay(UUID userId, String idempotencyKey, PaymentRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 100) {
            throw new BusinessRuleException("Idempotency-Key sarlavhasi majburiy va 100 belgidan oshmasligi kerak.");
        }
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Hamyon topilmadi."));
        String requestFingerprint = fingerprint(request);
        var existing = transactionRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (existing.isPresent()) {
            if (!MessageDigest.isEqual(
                    existing.get().getRequestFingerprint().getBytes(StandardCharsets.US_ASCII),
                    requestFingerprint.getBytes(StandardCharsets.US_ASCII))) {
                throw new BusinessConflictException("Idempotency-Key boshqa to‘lov so‘rovi bilan ishlatilgan.");
            }
            String terminalName = existing.get().getTerminalId() == null
                    ? "Test terminali"
                    : terminalRepository.findById(existing.get().getTerminalId()).map(Terminal::getName).orElse("Test terminali");
            return new PaymentResponse(TransactionSummary.from(existing.get()), WalletSummary.from(wallet), terminalName);
        }

        TransportCard card = cardRepository.findByIdAndUserId(request.cardId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transport kartasi topilmadi."));
        if (card.getStatus() != CardStatus.ACTIVE) {
            throw new BusinessRuleException("To‘lov uchun transport kartasi faol bo‘lishi kerak.");
        }
        Terminal terminal = terminalRepository.findById(request.terminalId())
                .orElseThrow(() -> new ResourceNotFoundException("Test terminali topilmadi."));
        if (terminal.getStatus() != TerminalStatus.ACTIVE) {
            throw new BusinessRuleException("Tanlangan terminal faol emas.");
        }
        if (terminal.getMode() != TerminalMode.TEST) {
            throw new BusinessRuleException("MVP faqat TEST rejimidagi terminalni qo‘llab-quvvatlaydi.");
        }
        Instant now = Instant.now();
        Tariff tariff = tariffRepository.findCurrent(
                        terminal.getTransportType(), TariffStatus.ACTIVE, now, PageRequest.of(0, 1)
                ).stream()
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException("Tanlangan transport turi uchun faol tarif topilmadi."));
        if (!"UZS".equals(tariff.getCurrency())) {
            throw new BusinessRuleException("MVP to‘lovlari faqat UZS valyutasida bajariladi.");
        }
        BigDecimal amount = tariff.getAmount().setScale(2);
        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new BusinessRuleException("Hamyonda to‘lov uchun mablag‘ yetarli emas.");
        }

        BigDecimal balanceBefore = wallet.getBalance();
        BigDecimal balanceAfter = balanceBefore.subtract(amount);
        wallet.debit(amount);
        TransactionRecord transaction = new TransactionRecord(
                userId,
                wallet.getId(),
                card.getId(),
                terminal.getId(),
                tariff.getId(),
                idempotencyKey,
                requestFingerprint,
                amount,
                balanceBefore,
                balanceAfter
        );
        TransactionRecord saved = transactionRepository.saveAndFlush(transaction);
        return new PaymentResponse(TransactionSummary.from(saved), WalletSummary.from(wallet), terminal.getName());
    }

    private String fingerprint(PaymentRequest request) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(("TRANSPORT_PAYMENT|" + request.cardId() + "|" + request.terminalId() + "|TEST")
                            .getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("To‘lov so‘rovini tekshirish amalga oshmadi.", exception);
        }
    }
}