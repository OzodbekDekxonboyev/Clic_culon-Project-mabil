package uz.atto.terminal;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.atto.tariff.TariffRepository;
import uz.atto.tariff.TariffStatus;
import uz.atto.terminal.dto.TerminalSummary;

import java.time.Instant;
import java.util.List;

@Service
public class TerminalService {
    private final TerminalRepository terminalRepository;
    private final TariffRepository tariffRepository;

    public TerminalService(TerminalRepository terminalRepository, TariffRepository tariffRepository) {
        this.terminalRepository = terminalRepository;
        this.tariffRepository = tariffRepository;
    }

    @Transactional(readOnly = true)
    public List<TerminalSummary> activeTestTerminals() {
        Instant now = Instant.now();
        return terminalRepository.findByStatusOrderByName(TerminalStatus.ACTIVE).stream()
                .filter(terminal -> terminal.getMode() == TerminalMode.TEST)
                .filter(terminal -> !tariffRepository.findCurrent(
                        terminal.getTransportType(), TariffStatus.ACTIVE, now, PageRequest.of(0, 1)
                ).isEmpty())
                .map(TerminalSummary::from)
                .toList();
    }
}