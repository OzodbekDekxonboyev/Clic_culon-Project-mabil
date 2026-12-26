package uz.atto.transaction.dto;

import java.util.List;

public record TransactionPageResponse(
        List<TransactionSummary> items,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}