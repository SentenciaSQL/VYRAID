package com.sentencia.sql.hub.integrations.steam;

import com.fasterxml.jackson.databind.JsonNode;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountRepository;
import com.sentencia.sql.hub.games.Game;
import com.sentencia.sql.hub.games.GameRepository;
import com.sentencia.sql.hub.identity.OAuthState;
import com.sentencia.sql.hub.identity.OAuthStateRepository;
import com.sentencia.sql.hub.infrastructure.config.VyraidProperties;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.users.User;
import com.sentencia.sql.hub.users.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SteamLinkService {

    private static final Pattern STEAM_ID = Pattern.compile("https://steamcommunity.com/openid/id/(\\d+)");

    private final SteamProperties steam;
    private final SteamClient client;
    private final OAuthStateRepository states;
    private final ConnectedAccountRepository accounts;
    private final GameRepository games;
    private final UserRepository users;
    private final VyraidProperties vyraid;
    private final SecureRandom random = new SecureRandom();

    public SteamLinkService(SteamProperties steam,
                            SteamClient client,
                            OAuthStateRepository states,
                            ConnectedAccountRepository accounts,
                            GameRepository games,
                            UserRepository users,
                            VyraidProperties vyraid) {
        this.steam = steam;
        this.client = client;
        this.states = states;
        this.accounts = accounts;
        this.games = games;
        this.users = users;
        this.vyraid = vyraid;
    }

    public String authorizationUrl(UUID userId) {
        if (!steam.isConfigured()) {
            throw ApiException.unavailable("STEAM_NOT_CONFIGURED", "Configura STEAM_API_KEY para vincular Steam.");
        }
        String state = randomState();
        OAuthState entity = new OAuthState();
        entity.setUserId(userId);
        entity.setProvider("steam");
        entity.setState(state);
        entity.setExpiresAt(Instant.now().plusSeconds(600));
        states.save(entity);
        String returnTo = UriComponentsBuilder.fromUriString(steam.getReturnTo())
                .queryParam("state", state)
                .build()
                .toUriString();
        return UriComponentsBuilder.fromUriString("https://steamcommunity.com/openid/login")
                .queryParam("openid.ns", "http://specs.openid.net/auth/2.0")
                .queryParam("openid.mode", "checkid_setup")
                .queryParam("openid.return_to", returnTo)
                .queryParam("openid.realm", steam.getRealm())
                .queryParam("openid.identity", "http://specs.openid.net/auth/2.0/identifier_select")
                .queryParam("openid.claimed_id", "http://specs.openid.net/auth/2.0/identifier_select")
                .build()
                .toUriString();
    }

    @Transactional
    public String handleCallback(Map<String, String> params) {
        String state = params.get("state");
        OAuthState stored = states.findByState(state)
                .orElseThrow(() -> ApiException.badRequest("OAUTH_STATE", "Estado OpenID inválido."));
        if (!client.verifyOpenId(params)) {
            throw ApiException.unauthorized("Steam no validó la aserción OpenID.");
        }
        String claimed = params.getOrDefault("openid.claimed_id", params.get("openid.identity"));
        Matcher matcher = STEAM_ID.matcher(claimed == null ? "" : claimed);
        if (!matcher.find()) {
            throw ApiException.badRequest("STEAM_ID", "No se pudo extraer el SteamID.");
        }
        String steamId = matcher.group(1);
        persist(stored.getUserId(), steamId);
        states.delete(stored);
        return vyraid.getFrontendUrl() + "/settings/accounts?linked=steam";
    }

    @Transactional
    public ConnectedAccount linkPublic(UUID userId, String vanityOrSteamId) {
        if (!steam.isConfigured()) {
            throw ApiException.unavailable("STEAM_NOT_CONFIGURED", "Configura STEAM_API_KEY.");
        }
        String steamId = vanityOrSteamId.trim();
        if (!steamId.matches("\\d{17}")) {
            JsonNode resolved = client.resolveVanity(steamId);
            if (resolved.path("response").path("success").asInt() != 1) {
                throw ApiException.notFound("No se encontró un perfil público de Steam con ese identificador.");
            }
            steamId = resolved.path("response").path("steamid").asText();
        }
        return persist(userId, steamId);
    }

    private ConnectedAccount persist(UUID userId, String steamId) {
        JsonNode summary = client.getPlayerSummaries(steamId);
        JsonNode players = summary.path("response").path("players");
        if (!players.isArray() || players.isEmpty()) {
            throw ApiException.notFound("Steam no devolvió un perfil público para ese identificador.");
        }
        JsonNode player = players.get(0);
        Game game = games.findById("steam").orElseThrow();
        User user = users.findById(userId).orElseThrow();
        ConnectedAccount account = accounts.findByUserIdAndGameIdAndExternalId(userId, "steam", steamId)
                .orElseGet(ConnectedAccount::new);
        account.setUser(user);
        account.setGame(game);
        account.setProvider("steam");
        account.setPlatform("pc");
        account.setExternalId(steamId);
        account.setDisplayName(player.path("personaname").asText());
        account.setStatus(ConnectedAccount.Status.LINKED);
        account.setMetadata(Map.of(
                "profileUrl", player.path("profileurl").asText(),
                "avatar", player.path("avatarfull").asText(),
                "visibility", player.path("communityvisibilitystate").asInt()
        ));
        return accounts.save(account);
    }

    private String randomState() {
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
