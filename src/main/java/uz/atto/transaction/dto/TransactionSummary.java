package uz.atto.transaction.dto;

import uz.atto.transaction.TransactionRecord;

import java.util.UUID;

public record TransactionSummary(
        UUID id,
        String type,
        String status,
        String amount,
        String currency,
        String balanceBefore,
        String balanceAfter,
        UUID cardId,
        UUID terminalId,
        UUID tariffId,
        String occurredAt,
        String mode,
        String failureCode
) {
    public static TransactionSummary from(TransactionRecord transaction) {
        return new TransactionSummary(
                transaction.getId(),
                transaction.getType().name(),
                transaction.getStatus().name(),
                transaction.getAmount().toPlainString(),
                transaction.getCurrency(),
                transaction.getBalanceBefore() == null ? null : transaction.getBalanceBefore().toPlainString(),
                transaction.getBalanceAfter() == null ? null : transaction.getBalanceAfter().toPlainString(),
                transaction.getCardId(),
                transaction.getTerminalId(),
                transaction.getTariffId(),
                transaction.getOccurredAt().toString(),
                transaction.getMode(),
                transaction.getFailureCode()
        );
    }
}