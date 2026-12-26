package uz.atto.terminal.dto;

import uz.atto.terminal.Terminal;

import java.util.UUID;

public record TerminalSummary(UUID id, String name, String transportType, String mode) {
    public static TerminalSummary from(Terminal terminal) {
        return new TerminalSummary(terminal.getId(), terminal.getName(), terminal.getTransportType().name(), terminal.getMode().name());
    }
}