package uz.atto.card.dto;

import uz.atto.card.TransportCard;

import java.time.Instant;
import java.util.UUID;

public record TransportCardSummary(UUID id, String maskedNumber, String status, String type, Instant createdAt) {
    public static TransportCardSummary from(TransportCard card) {
        return new TransportCardSummary(
                card.getId(),
                "•••• " + card.getCardLast4(),
                card.getStatus().name(),
                card.getType().name(),
                card.getCreatedAt()
        );
    }
}