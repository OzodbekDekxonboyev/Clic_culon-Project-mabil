package uz.atto.wallet.dto;

import uz.atto.wallet.Wallet;

import java.time.Instant;
import java.util.UUID;

public record WalletSummary(UUID id, String balance, String currency, Instant updatedAt) {
    public static WalletSummary from(Wallet wallet) {
        return new WalletSummary(wallet.getId(), wallet.getBalance().toPlainString(), wallet.getCurrency(), wallet.getUpdatedAt());
    }
}