package uz.atto.tariff;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.atto.terminal.TransportType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TariffRepository extends JpaRepository<Tariff, UUID> {
    @Query("select tariff from Tariff tariff where tariff.transportType = :transportType " +
            "and tariff.status = :status " +
            "and tariff.effectiveFrom <= :now " +
            "and (tariff.effectiveTo is null or tariff.effectiveTo > :now) " +
            "order by tariff.effectiveFrom desc")
    List<Tariff> findCurrent(
            @Param("transportType") TransportType transportType,
            @Param("status") TariffStatus status,
            @Param("now") Instant now,
            Pageable pageable
    );

    boolean existsByNameAndTransportType(String name, TransportType transportType);
}