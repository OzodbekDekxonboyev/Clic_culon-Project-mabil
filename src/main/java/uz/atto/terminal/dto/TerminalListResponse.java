package uz.atto.terminal.dto;

import java.util.List;

public record TerminalListResponse(List<TerminalSummary> items) {
}