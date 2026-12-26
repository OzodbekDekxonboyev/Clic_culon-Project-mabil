package uz.atto.transaction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transactions")
public class TransactionRecord {
    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "wallet_id", nullable = false)
    private UUID walletId;

    @Column(name = "card_id")
    private UUID cardId;

    @Column(name = "terminal_id")
    private UUID terminalId;

    @Column(name = "tariff_id")
    private UUID tariffId;

    @Column(name = "original_transaction_id")
    private UUID originalTransactionId;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "request_fingerprint", nullable = false, length = 64)
    private String requestFingerprint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "balance_before", precision = 19, scale = 2)
    private BigDecimal balanceBefore;

    @Column(name = "balance_after", precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(nullable = false, length = 20)
    private String mode;

    @Column(name = "failure_code", length = 50)
    private String failureCode;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected TransactionRecord() {
    }

    public TransactionRecord(
            UUID userId,
            UUID walletId,
            String idempotencyKey,
            String requestFingerprint,
            BigDecimal amount,
            BigDecimal balanceBefore,
            BigDecimal balanceAfter
    ) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.walletId = walletId;
        this.idempotencyKey = idempotencyKey;
        this.requestFingerprint = requestFingerprint;
        this.type = TransactionType.TOP_UP;
        this.status = TransactionStatus.SUCCESS;
        this.amount = amount;
        this.currency = "UZS";
        this.balanceBefore = balanceBefore;
        this.balanceAfter = balanceAfter;
        this.mode = "TEST";
        Instant now = Instant.now();
        this.occurredAt = now;
        this.createdAt = now;
    }

    public TransactionRecord(
            UUID userId,
            UUID walletId,
            UUID cardId,
            UUID terminalId,
            UUID tariffId,
            String idempotencyKey,
            String requestFingerprint,
            BigDecimal amount,
            BigDecimal balanceBefore,
            BigDecimal balanceAfter
    ) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.walletId = walletId;
        this.cardId = cardId;
        this.terminalId = terminalId;
        this.tariffId = tariffId;
        this.idempotencyKey = idempotencyKey;
        this.requestFingerprint = requestFingerprint;
        this.type = TransactionType.TRANSPORT_PAYMENT;
        this.status = TransactionStatus.SUCCESS;
        this.amount = amount;
        this.currency = "UZS";
        this.balanceBefore = balanceBefore;
        this.balanceAfter = balanceAfter;
        this.mode = "TEST";
        Instant now = Instant.now();
        this.occurredAt = now;
        this.createdAt = now;
    }

    @PrePersist
    void onCreate() {
        if (occurredAt == null) {
            occurredAt = Instant.now();
        }
        if (createdAt == null) {
            createdAt = occurredAt;
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getWalletId() {
        return walletId;
    }

    public UUID getCardId() {
        return cardId;
    }

    public UUID getTerminalId() {
        return terminalId;
    }

    public UUID getTariffId() {
        return tariffId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getRequestFingerprint() {
        return requestFingerprint;
    }

    public TransactionType getType() {
        return type;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getBalanceBefore() {
        return balanceBefore;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public String getMode() {
        return mode;
    }

    public String getFailureCode() {
        return failureCode;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}