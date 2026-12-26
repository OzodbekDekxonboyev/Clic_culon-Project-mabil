package uz.atto.payment.dto;

import uz.atto.transaction.dto.TransactionSummary;
import uz.atto.wallet.dto.WalletSummary;

public record PaymentResponse(TransactionSummary transaction, WalletSummary wallet, String terminalName) {
}