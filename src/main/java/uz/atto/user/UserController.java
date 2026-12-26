package uz.atto.user;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.atto.auth.AttoUserPrincipal;
import uz.atto.auth.dto.UserSummary;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    @GetMapping("/me")
    public UserSummary currentUser(@AuthenticationPrincipal AttoUserPrincipal principal) {
        return UserSummary.from(principal);
    }
}