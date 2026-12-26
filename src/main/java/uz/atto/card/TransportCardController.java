package uz.atto.card;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.atto.auth.AttoUserPrincipal;
import uz.atto.card.dto.AddTransportCardRequest;
import uz.atto.card.dto.TransportCardListResponse;
import uz.atto.card.dto.TransportCardSummary;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cards")
public class TransportCardController {
    private final TransportCardService cardService;

    public TransportCardController(TransportCardService cardService) {
        this.cardService = cardService;
    }

    @GetMapping
    public TransportCardListResponse list(@AuthenticationPrincipal AttoUserPrincipal principal) {
        return new TransportCardListResponse(cardService.list(principal.getId()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransportCardSummary add(
            @AuthenticationPrincipal AttoUserPrincipal principal,
            @Valid @RequestBody AddTransportCardRequest request
    ) {
        return cardService.add(principal.getId(), request);
    }

    @PatchMapping("/{id}/block")
    public TransportCardSummary block(@AuthenticationPrincipal AttoUserPrincipal principal, @PathVariable UUID id) {
        return cardService.block(principal.getId(), id);
    }

    @PatchMapping("/{id}/unblock")
    public TransportCardSummary unblock(@AuthenticationPrincipal AttoUserPrincipal principal, @PathVariable UUID id) {
        return cardService.unblock(principal.getId(), id);
    }

    @PatchMapping("/{id}/main")
    public TransportCardSummary makeMain(@AuthenticationPrincipal AttoUserPrincipal principal, @PathVariable UUID id) {
        return cardService.makeMain(principal.getId(), id);
    }
}