package com.sentencia.sql.hub.challenges;

import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountService;
import com.sentencia.sql.hub.infrastructure.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/challenges")
@Tag(name = "Challenges")
public class ChallengeController {

    private final ConnectedAccountService accounts;
    private final ChallengeRepository challenges;

    public ChallengeController(ConnectedAccountService accounts, ChallengeRepository challenges) {
        this.accounts = accounts;
        this.challenges = challenges;
    }

    @GetMapping("/{accountId}")
    @Operation(summary = "Desafíos y progreso sincronizados")
    public List<Challenge> list(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID accountId) {
        accounts.requireOwned(principal.id(), accountId);
        return challenges.findByConnectedAccountId(accountId);
    }
}
