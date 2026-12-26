package uz.atto.wallet;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.atto.common.error.BusinessConflictException;
import uz.atto.common.error.BusinessRuleException;
import uz.atto.common.error.ResourceNotFoundException;
import uz.atto.transaction.TransactionRecord;
import uz.atto.transaction.TransactionRepository;
import uz.atto.transaction.dto.TransactionPageResponse;
import uz.atto.transaction.dto.TransactionSummary;
import uz.atto.wallet.dto.TopUpRequest;
import uz.atto.wallet.dto.WalletSummary;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class TopUpService {
    private static final BigDecimal MAX_TEST_TOP_UP = new BigDecimal("1000000");
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    public TopUpService(WalletRepository walletRepository, TransactionRepository transactionRepository) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public WalletSummary getWallet(UUID userId) {
        return walletRepository.findByUserId(userId)
                .map(WalletSummary::from)
                .orElseThrow(() -> new ResourceNotFoundException("Hamyon topilmadi."));
    }

    @Transactional
    public TransactionSummary topUp(UUID userId, String idempotencyKey, TopUpRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 100) {
            throw new BusinessRuleException("Idempotency-Key sarlavhasi majburiy va 100 belgidan oshmasligi kerak.");
        }
        BigDecimal amount = new BigDecimal(request.amount()).setScale(2);
        if (amount.signum() <= 0 || amount.compareTo(MAX_TEST_TOP_UP) > 0) {
            throw new BusinessRuleException("Test to‘ldirish summasi 1 dan 1 000 000 UZS gacha bo‘lishi kerak.");
        }

        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Hamyon topilmadi."));
        String fingerprint = fingerprint(amount);
        var existing = transactionRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (existing.isPresent()) {
            if (!MessageDigest.isEqual(
                    existing.get().getRequestFingerprint().getBytes(StandardCharsets.US_ASCII),
                    fingerprint.getBytes(StandardCharsets.US_ASCII))) {
                throw new BusinessConflictException("Idempotency-Key boshqa so‘rov mazmuni bilan ishlatilgan.");
            }
            return TransactionSummary.from(existing.get());
        }

        BigDecimal balanceBefore = wallet.getBalance();
        BigDecimal balanceAfter = balanceBefore.add(amount);
        wallet.credit(amount);
        TransactionRecord transaction = new TransactionRecord(
                userId,
                wallet.getId(),
                idempotencyKey,
                fingerprint,
                amount,
                balanceBefore,
                balanceAfter
        );
        return TransactionSummary.from(transactionRepository.saveAndFlush(transaction));
    }

    @Transactional(readOnly = true)
    public TransactionPageResponse history(UUID userId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessRuleException("Sahifalash parametrlari yaroqsiz (size 1–100 bo‘lishi kerak).");
        }
        Page<TransactionRecord> result = transactionRepository.findByUserIdOrderByOccurredAtDesc(userId, PageRequest.of(page, size));
        return new TransactionPageResponse(
                result.getContent().stream().map(TransactionSummary::from).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    private String fingerprint(BigDecimal amount) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(("TOP_UP|" + amount.toPlainString() + "|UZS|TEST").getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("So‘rovni tekshirish amalga oshmadi.", exception);
        }
    }
}