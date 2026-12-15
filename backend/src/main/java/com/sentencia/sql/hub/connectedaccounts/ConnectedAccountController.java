package com.sentencia.sql.hub.connectedaccounts;

import com.sentencia.sql.hub.connectedaccounts.dto.ConnectedAccountDtos.ConnectedAccountResponse;
import com.sentencia.sql.hub.connectedaccounts.dto.ConnectedAccountDtos.LinkStartResponse;
import com.sentencia.sql.hub.connectedaccounts.dto.ConnectedAccountDtos.SteamLinkRequest;
import com.sentencia.sql.hub.infrastructure.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/connected-accounts")
@Tag(name = "Connected accounts")
public class ConnectedAccountController {

    private final ConnectedAccountService accounts;

    public ConnectedAccountController(ConnectedAccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    @Operation(summary = "Cuentas de videojuegos vinculadas")
    public List<ConnectedAccountResponse> list(@AuthenticationPrincipal UserPrincipal principal) {
        return accounts.list(principal.id());
    }

    @PostMapping("/{gameId}/link")
    @Operation(summary = "Iniciar vinculación oficial de una cuenta")
    public LinkStartResponse start(@AuthenticationPrincipal UserPrincipal principal, @PathVariable String gameId) {
        return accounts.startLink(principal.id(), gameId);
    }

    @PostMapping("/steam/public")
    @Operation(summary = "Vincular un perfil público de Steam por SteamID o vanity URL")
    public ConnectedAccountResponse steamPublic(@AuthenticationPrincipal UserPrincipal principal,
                                                @RequestBody SteamLinkRequest request) {
        return accounts.linkSteamPublic(principal.id(), request.vanityOrSteamId());
    }

    @PostMapping("/league-of-legends")
    @Operation(summary = "Vincular un invocador público de League of Legends por Riot ID")
    public ConnectedAccountResponse league(@AuthenticationPrincipal UserPrincipal principal,
                                           @RequestBody Map<String, String> body) {
        return accounts.linkLeague(principal.id(), body.getOrDefault("riotId", ""));
    }

    @DeleteMapping("/{accountId}")
    @Operation(summary = "Desvincular una cuenta")
    public void unlink(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID accountId) {
        accounts.unlink(principal.id(), accountId);
    }
}
