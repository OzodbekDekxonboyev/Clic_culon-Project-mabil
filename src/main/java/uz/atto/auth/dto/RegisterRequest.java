package uz.atto.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Size(max = 24) @Pattern(regexp = "^[+0-9()\\s-]+$") String phone,
        @NotBlank @Size(min = 12, max = 72) String password,
        @NotBlank @Size(min = 12, max = 72) String passwordConfirmation
) {
}