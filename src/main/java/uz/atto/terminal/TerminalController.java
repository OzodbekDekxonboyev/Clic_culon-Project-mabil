package uz.atto.terminal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.atto.terminal.dto.TerminalListResponse;

@RestController
@RequestMapping("/api/v1/terminals")
public class TerminalController {
    private final TerminalService terminalService;

    public TerminalController(TerminalService terminalService) {
        this.terminalService = terminalService;
    }

    @GetMapping
    public TerminalListResponse listActiveTestTerminals() {
        return new TerminalListResponse(terminalService.activeTestTerminals());
    }
}