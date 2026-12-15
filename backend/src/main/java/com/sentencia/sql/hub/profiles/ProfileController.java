package com.sentencia.sql.hub.profiles;

import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountService;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.infrastructure.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/profiles")
@Tag(name = "Profiles")
public class ProfileController {

    private final ConnectedAccountService accounts;
    private final PlayerProfileRepository profiles;

    public ProfileController(ConnectedAccountService accounts, PlayerProfileRepository profiles) {
        this.accounts = accounts;
        this.profiles = profiles;
    }

    @GetMapping("/{accountId}")
    @Operation(summary = "Perfil sincronizado de una cuenta conectada")
    public PlayerProfile get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID accountId) {
        ConnectedAccount account = accounts.requireOwned(principal.id(), accountId);
        return profiles.findByConnectedAccountId(account.getId())
                .orElseThrow(() -> ApiException.notFound("Aún no hay un perfil sincronizado. Ejecuta una sincronización."));
    }
}
