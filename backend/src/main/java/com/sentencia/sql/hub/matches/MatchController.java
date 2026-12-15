package com.sentencia.sql.hub.matches;

import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountService;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.infrastructure.http.PageResponse;
import com.sentencia.sql.hub.infrastructure.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/matches")
@Tag(name = "Matches")
public class MatchController {

    private final ConnectedAccountService accounts;
    private final MatchRepository matches;

    public MatchController(ConnectedAccountService accounts, MatchRepository matches) {
        this.accounts = accounts;
        this.matches = matches;
    }

    @GetMapping("/{accountId}")
    @Operation(summary = "Historial de partidas sincronizado y paginado")
    public PageResponse<Match> list(@AuthenticationPrincipal UserPrincipal principal,
                                    @PathVariable UUID accountId,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        accounts.requireOwned(principal.id(), accountId);
        return PageResponse.from(matches.findByConnectedAccountIdOrderByStartedAtDesc(
                accountId, PageRequest.of(page, Math.min(size, 50))));
    }

    @GetMapping("/{accountId}/{matchId}")
    public Match detail(@AuthenticationPrincipal UserPrincipal principal,
                        @PathVariable UUID accountId,
                        @PathVariable UUID matchId) {
        accounts.requireOwned(principal.id(), accountId);
        return matches.findByIdAndConnectedAccountId(matchId, accountId)
                .orElseThrow(() -> ApiException.notFound("Partida no encontrada."));
    }
}
