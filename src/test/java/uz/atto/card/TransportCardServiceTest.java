package uz.atto.card;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uz.atto.card.dto.AddTransportCardRequest;
import uz.atto.common.error.BusinessConflictException;
import uz.atto.common.error.ResourceNotFoundException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransportCardServiceTest {
    private static final UUID USER_ID = UUID.randomUUID();
    private final CardFingerprintService fingerprintService = new CardFingerprintService("test-only-key-for-unit-tests-32-bytes");

    @Mock
    private TransportCardRepository cardRepository;

    private TransportCardService cardService;

    @BeforeEach
    void setUp() {
        cardService = new TransportCardService(cardRepository, fingerprintService);
    }

    @Test
    void firstCardIsMainAndOnlyLastFourDigitsAreReturned() {
        when(cardRepository.existsByCardNumberFingerprint(any())).thenReturn(false);
        when(cardRepository.existsByUserIdAndType(USER_ID, CardType.MAIN)).thenReturn(false);
        when(cardRepository.saveAndFlush(any(TransportCard.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = cardService.add(USER_ID, new AddTransportCardRequest("1234 5678 9012", CardType.RESERVE));

        assertThat(result.maskedNumber()).isEqualTo("•••• 9012");
        assertThat(result.type()).isEqualTo("MAIN");
    }

    @Test
    void rejectsCardAlreadyRegistered() {
        when(cardRepository.existsByCardNumberFingerprint(any())).thenReturn(true);

        assertThatThrownBy(() -> cardService.add(USER_ID, new AddTransportCardRequest("123456789012", CardType.MAIN)))
                .isInstanceOf(DuplicateCardException.class);
        verify(cardRepository, never()).saveAndFlush(any());
    }

    @Test
    void passengerCannotBlockAnotherUsersCard() {
        UUID cardId = UUID.randomUUID();
        when(cardRepository.findByIdAndUserId(cardId, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.block(USER_ID, cardId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void expiredCardCannotBeUnblocked() {
        UUID cardId = UUID.randomUUID();
        TransportCard expired = new TransportCard(USER_ID, "fingerprint", "9012", CardType.MAIN);
        setExpiredStatus(expired);
        when(cardRepository.findByIdAndUserId(cardId, USER_ID)).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> cardService.unblock(USER_ID, cardId))
                .isInstanceOf(BusinessConflictException.class);
    }

    @Test
    void selectingMainCardDemotesPreviousMain() {
        UUID reserveId = UUID.randomUUID();
        TransportCard oldMain = new TransportCard(USER_ID, "old-main-fingerprint", "1111", CardType.MAIN);
        TransportCard reserve = new TransportCard(USER_ID, "reserve-fingerprint", "2222", CardType.RESERVE);
        setId(reserve, reserveId);
        when(cardRepository.findByUserIdForUpdate(USER_ID)).thenReturn(java.util.List.of(oldMain, reserve));
        when(cardRepository.saveAndFlush(reserve)).thenReturn(reserve);

        var result = cardService.makeMain(USER_ID, reserveId);

        assertThat(result.type()).isEqualTo("MAIN");
        assertThat(oldMain.getType()).isEqualTo(CardType.RESERVE);
        assertThat(reserve.getType()).isEqualTo(CardType.MAIN);
    }

    private void setExpiredStatus(TransportCard card) {
        try {
            var status = TransportCard.class.getDeclaredField("status");
            status.setAccessible(true);
            status.set(card, CardStatus.EXPIRED);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private void setId(TransportCard card, UUID id) {
        try {
            var identifier = TransportCard.class.getDeclaredField("id");
            identifier.setAccessible(true);
            identifier.set(card, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}