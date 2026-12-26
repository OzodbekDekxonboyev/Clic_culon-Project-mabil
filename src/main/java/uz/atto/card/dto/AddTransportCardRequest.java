package uz.atto.card.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import uz.atto.card.CardType;

public record AddTransportCardRequest(
        @NotBlank @Size(max = 32) @Pattern(regexp = "^[0-9\\s-]+$") String cardNumber,
        @NotNull CardType type
) {
}