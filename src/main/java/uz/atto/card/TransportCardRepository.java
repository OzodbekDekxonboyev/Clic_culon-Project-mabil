package uz.atto.card;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransportCardRepository extends JpaRepository<TransportCard, UUID> {
    List<TransportCard> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<TransportCard> findByIdAndUserId(UUID id, UUID userId);

    boolean existsByCardNumberFingerprint(String cardNumberFingerprint);

    boolean existsByUserIdAndType(UUID userId, CardType type);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select card from TransportCard card where card.userId = :userId order by card.id")
    List<TransportCard> findByUserIdForUpdate(@Param("userId") UUID userId);
}