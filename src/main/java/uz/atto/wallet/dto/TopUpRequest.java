package uz.atto.wallet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TopUpRequest(
        @NotBlank @Size(max = 17) @Pattern(regexp = "^[0-9]+$") String amount
) {
}