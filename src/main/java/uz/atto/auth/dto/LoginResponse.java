package uz.atto.auth.dto;

public record LoginResponse(UserSummary user, String csrfToken, String mode) {
}