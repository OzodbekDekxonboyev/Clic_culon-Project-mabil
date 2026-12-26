package uz.atto.card;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.atto.card.dto.AddTransportCardRequest;
import uz.atto.card.dto.TransportCardSummary;
import uz.atto.common.error.BusinessConflictException;
import uz.atto.common.error.BusinessRuleException;
import uz.atto.common.error.ResourceNotFoundException;

import java.util.List;
import java.util.UUID;

@Service
public class TransportCardService {
    private final TransportCardRepository cardRepository;
    private final CardFingerprintService fingerprintService;

    public TransportCardService(TransportCardRepository cardRepository, CardFingerprintService fingerprintService) {
        this.cardRepository = cardRepository;
        this.fingerprintService = fingerprintService;
    }

    @Transactional(readOnly = true)
    public List<TransportCardSummary> list(UUID userId) {
        return cardRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(TransportCardSummary::from)
                .toList();
    }

    @Transactional
    public TransportCardSummary add(UUID userId, AddTransportCardRequest request) {
        String normalizedNumber = request.cardNumber().replaceAll("[\\s-]", "");
        if (normalizedNumber.length() < 8 || normalizedNumber.length() > 24) {
            throw new BusinessRuleException("Transport karta raqami 8 dan 24 tagacha raqamdan iborat bo‘lishi kerak.");
        }
        String fingerprint = fingerprintService.fingerprint(normalizedNumber);
        if (cardRepository.existsByCardNumberFingerprint(fingerprint)) {
            throw new DuplicateCardException();
        }
        if (request.type() == CardType.MAIN && cardRepository.existsByUserIdAndType(userId, CardType.MAIN)) {
            throw new BusinessConflictException("Sizda allaqachon asosiy transport karta bor.");
        }
        CardType type = cardRepository.existsByUserIdAndType(userId, CardType.MAIN)
                ? request.type()
                : CardType.MAIN;
        TransportCard card = new TransportCard(
                userId,
                fingerprint,
                normalizedNumber.substring(normalizedNumber.length() - 4),
                type
        );
        try {
            return TransportCardSummary.from(cardRepository.saveAndFlush(card));
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessConflictException("Karta takrorlangan yoki asosiy karta qoidasi buzilgan.");
        }
    }

    @Transactional
    public TransportCardSummary block(UUID userId, UUID cardId) {
        TransportCard card = getOwnedCard(userId, cardId);
        if (card.getStatus() == CardStatus.EXPIRED) {
            throw new BusinessConflictException("Muddati tugagan kartani bloklab bo‘lmaydi.");
        }
        card.block();
        return TransportCardSummary.from(card);
    }

    @Transactional
    public TransportCardSummary unblock(UUID userId, UUID cardId) {
        TransportCard card = getOwnedCard(userId, cardId);
        if (card.getStatus() == CardStatus.EXPIRED) {
            throw new BusinessConflictException("Muddati tugagan kartani faollashtirib bo‘lmaydi.");
        }
        card.unblock();
        return TransportCardSummary.from(card);
    }

    @Transactional
    public TransportCardSummary makeMain(UUID userId, UUID cardId) {
        List<TransportCard> cards = cardRepository.findByUserIdForUpdate(userId);
        TransportCard selected = cards.stream()
                .filter(card -> card.getId().equals(cardId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Transport kartasi topilmadi."));
        if (selected.getStatus() != CardStatus.ACTIVE) {
            throw new BusinessConflictException("Faqat faol kartani asosiy qilib tanlash mumkin.");
        }
        if (selected.getType() == CardType.MAIN) {
            return TransportCardSummary.from(selected);
        }
        cards.stream()
                .filter(card -> card.getType() == CardType.MAIN)
                .forEach(TransportCard::makeReserve);
        cardRepository.flush();
        selected.makeMain();
        return TransportCardSummary.from(cardRepository.saveAndFlush(selected));
    }

    private TransportCard getOwnedCard(UUID userId, UUID cardId) {
        return cardRepository.findByIdAndUserId(cardId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transport kartasi topilmadi."));
    }
}