package uz.atto.payment.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PaymentRequest(@NotNull UUID cardId, @NotNull UUID terminalId) {
}