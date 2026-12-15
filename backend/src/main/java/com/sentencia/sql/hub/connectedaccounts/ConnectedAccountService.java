package com.sentencia.sql.hub.connectedaccounts;

import com.sentencia.sql.hub.connectedaccounts.dto.ConnectedAccountDtos.ConnectedAccountResponse;
import com.sentencia.sql.hub.connectedaccounts.dto.ConnectedAccountDtos.LinkStartResponse;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.integrations.bungie.BungieOAuthService;
import com.sentencia.sql.hub.integrations.riot.LeagueLinkService;
import com.sentencia.sql.hub.integrations.steam.SteamLinkService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ConnectedAccountService {

    private final ConnectedAccountRepository accounts;
    private final BungieOAuthService bungie;
    private final SteamLinkService steam;
    private final LeagueLinkService league;

    public ConnectedAccountService(ConnectedAccountRepository accounts,
                                   BungieOAuthService bungie,
                                   SteamLinkService steam,
                                   LeagueLinkService league) {
        this.accounts = accounts;
        this.bungie = bungie;
        this.steam = steam;
        this.league = league;
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<ConnectedAccountResponse> list(UUID userId) {
        return accounts.findByUserId(userId).stream().map(ConnectedAccountResponse::from).toList();
    }

    public ConnectedAccount requireOwned(UUID userId, UUID accountId) {
        return accounts.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> ApiException.notFound("Cuenta conectada no encontrada."));
    }

    public LinkStartResponse startLink(UUID userId, String gameId) {
        return switch (gameId) {
            case "destiny2" -> new LinkStartResponse(bungie.authorizationUrl(userId, null), "bungie", "READY");
            case "steam" -> new LinkStartResponse(steam.authorizationUrl(userId), "steam", "READY");
            case "league-of-legends" -> new LinkStartResponse(null, "riot", "RIOT_ID_REQUIRED");
            case "valorant" -> throw ApiException.unavailable("REQUIRES_APPROVAL",
                    "VALORANT requiere una asociación y aprobación de Riot. La integración no está activa.");
            case "call-of-duty" -> throw ApiException.unavailable("PLANNED",
                    "Call of Duty no tiene API oficial para terceros. No se usa scraping.");
            default -> throw ApiException.notFound("Videojuego no soportado.");
        };
    }

    public ConnectedAccountResponse linkSteamPublic(UUID userId, String vanityOrSteamId) {
        return ConnectedAccountResponse.from(steam.linkPublic(userId, vanityOrSteamId));
    }

    public ConnectedAccountResponse linkLeague(UUID userId, String riotId) {
        return ConnectedAccountResponse.from(league.link(userId, riotId));
    }

    @Transactional
    public void unlink(UUID userId, UUID accountId) {
        ConnectedAccount account = requireOwned(userId, accountId);
        accounts.delete(account);
    }
}
