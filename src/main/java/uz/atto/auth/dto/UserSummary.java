package uz.atto.auth.dto;

import uz.atto.auth.AttoUserPrincipal;
import uz.atto.user.User;
import uz.atto.user.UserRole;

import java.util.UUID;

public record UserSummary(UUID id, String firstName, String lastName, String phoneMasked, UserRole role) {
    public static UserSummary from(User user) {
        return new UserSummary(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                maskPhone(user.getPhoneNormalized()),
                user.getRole()
        );
    }

    public static UserSummary from(AttoUserPrincipal principal) {
        return new UserSummary(
                principal.getId(),
                principal.getFirstName(),
                principal.getLastName(),
                maskPhone(principal.getPhoneNormalized()),
                principal.getRole()
        );
    }

    private static String maskPhone(String phone) {
        return phone.substring(0, 4) + " ** *** **" + phone.substring(phone.length() - 2);
    }
}