package uz.atto.terminal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TerminalRepository extends JpaRepository<Terminal, UUID> {
    List<Terminal> findByStatusOrderByName(TerminalStatus status);

    Optional<Terminal> findByIdAndStatus(UUID id, TerminalStatus status);

    boolean existsByTerminalCode(String terminalCode);
}