package uz.atto.wallet;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.atto.auth.AttoUserPrincipal;
import uz.atto.transaction.dto.TransactionSummary;
import uz.atto.wallet.dto.TopUpRequest;
import uz.atto.wallet.dto.WalletSummary;

@Validated
@RestController
@RequestMapping("/api/v1")
public class WalletController {
    private final TopUpService topUpService;

    public WalletController(TopUpService topUpService) {
        this.topUpService = topUpService;
    }

    @GetMapping("/wallet")
    public WalletSummary getWallet(@AuthenticationPrincipal AttoUserPrincipal principal) {
        return topUpService.getWallet(principal.getId());
    }

    @PostMapping("/wallet/top-ups")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionSummary topUp(
            @AuthenticationPrincipal AttoUserPrincipal principal,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
            @Valid @RequestBody TopUpRequest request
    ) {
        return topUpService.topUp(principal.getId(), idempotencyKey, request);
    }
}