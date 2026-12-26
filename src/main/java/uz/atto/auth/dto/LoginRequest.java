package uz.atto.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 24) String phone,
        @NotBlank @Size(max = 72) String password
) {
}