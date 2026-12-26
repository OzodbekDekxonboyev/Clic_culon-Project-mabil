package uz.atto.card;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transport_cards")
public class TransportCard {
    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "card_number_fingerprint", nullable = false, unique = true, length = 64)
    private String cardNumberFingerprint;

    @Column(name = "card_last4", nullable = false, length = 4)
    private String cardLast4;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CardStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CardType type;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TransportCard() {
    }

    public TransportCard(UUID userId, String cardNumberFingerprint, String cardLast4, CardType type) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.cardNumberFingerprint = cardNumberFingerprint;
        this.cardLast4 = cardLast4;
        this.status = CardStatus.ACTIVE;
        this.type = type;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (updatedAt == null) {
            updatedAt = createdAt;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void block() {
        status = CardStatus.BLOCKED;
    }

    public void unblock() {
        status = CardStatus.ACTIVE;
    }

    public void makeMain() {
        type = CardType.MAIN;
    }

    public void makeReserve() {
        type = CardType.RESERVE;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getCardLast4() {
        return cardLast4;
    }

    public CardStatus getStatus() {
        return status;
    }

    public CardType getType() {
        return type;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}