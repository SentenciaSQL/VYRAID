package com.sentencia.sql.hub.integrations.bungie;

import com.fasterxml.jackson.databind.JsonNode;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountRepository;
import com.sentencia.sql.hub.games.Game;
import com.sentencia.sql.hub.games.GameRepository;
import com.sentencia.sql.hub.identity.OAuthState;
import com.sentencia.sql.hub.identity.OAuthStateRepository;
import com.sentencia.sql.hub.infrastructure.config.VyraidProperties;
import com.sentencia.sql.hub.infrastructure.crypto.TokenEncryptor;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.users.User;
import com.sentencia.sql.hub.users.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class BungieOAuthService {

    private final BungieProperties bungie;
    private final BungieClient client;
    private final OAuthStateRepository states;
    private final ConnectedAccountRepository accounts;
    private final GameRepository games;
    private final UserRepository users;
    private final TokenEncryptor encryptor;
    private final VyraidProperties vyraid;
    private final SecureRandom random = new SecureRandom();

    public BungieOAuthService(BungieProperties bungie,
                              BungieClient client,
                              OAuthStateRepository states,
                              ConnectedAccountRepository accounts,
                              GameRepository games,
                              UserRepository users,
                              TokenEncryptor encryptor,
                              VyraidProperties vyraid) {
        this.bungie = bungie;
        this.client = client;
        this.states = states;
        this.accounts = accounts;
        this.games = games;
        this.users = users;
        this.encryptor = encryptor;
        this.vyraid = vyraid;
    }

    public String authorizationUrl(UUID userId, String redirectAfter) {
        if (!bungie.isConfigured()) {
            throw ApiException.unavailable("BUNGIE_NOT_CONFIGURED",
                    "Destiny 2 no está configurado. Añade BUNGIE_API_KEY, BUNGIE_CLIENT_ID y BUNGIE_CLIENT_SECRET.");
        }
        String state = randomState();
        OAuthState entity = new OAuthState();
        entity.setUserId(userId);
        entity.setProvider("bungie");
        entity.setState(state);
        entity.setRedirectAfter(redirectAfter);
        entity.setExpiresAt(Instant.now().plusSeconds(600));
        states.save(entity);
        return UriComponentsBuilder.fromUriString(bungie.getApiBase() + "/en/OAuth/Authorize")
                .queryParam("client_id", bungie.getClientId())
                .queryParam("response_type", "code")
                .queryParam("state", state)
                .build()
                .toUriString();
    }

    @Transactional
    public String handleCallback(String code, String state) {
        OAuthState stored = states.findByState(state)
                .orElseThrow(() -> ApiException.badRequest("OAUTH_STATE", "Estado OAuth inválido."));
        if (stored.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.badRequest("OAUTH_STATE", "El estado OAuth ha caducado.");
        }
        JsonNode token = client.exchangeCode(code);
        String access = token.path("access_token").asText(null);
        String refresh = token.path("refresh_token").asText(null);
        long expiresIn = token.path("expires_in").asLong(3600);
        if (access == null) {
            throw ApiException.unavailable("BUNGIE_TOKEN", "Bungie no devolvió un access token.");
        }
        JsonNode membershipsRoot = client.memberships(access);
        JsonNode response = client.requireResponse(membershipsRoot);
        JsonNode destinyMemberships = response.path("destinyMemberships");
        if (!destinyMemberships.isArray() || destinyMemberships.isEmpty()) {
            throw ApiException.badRequest("NO_DESTINY_MEMBERSHIP", "Esta cuenta de Bungie no tiene un perfil de Destiny 2.");
        }
        JsonNode primary = pickPrimary(response, destinyMemberships);
        String membershipId = primary.path("membershipId").asText();
        int membershipType = primary.path("membershipType").asInt();
        String displayName = firstNonBlank(
                primary.path("bungieGlobalDisplayName").asText(null),
                primary.path("displayName").asText(null),
                "Guardian"
        );
        String platform = platformName(membershipType);
        Game game = games.findById("destiny2").orElseThrow();
        User user = users.findById(stored.getUserId()).orElseThrow();
        ConnectedAccount account = accounts
                .findByUserIdAndGameIdAndExternalId(user.getId(), "destiny2", membershipId)
                .orElseGet(ConnectedAccount::new);
        account.setUser(user);
        account.setGame(game);
        account.setProvider("bungie");
        account.setPlatform(platform);
        account.setExternalId(membershipId);
        account.setDisplayName(displayName);
        account.setAccessTokenEncrypted(encryptor.encrypt(access));
        account.setRefreshTokenEncrypted(encryptor.encrypt(refresh));
        account.setTokenExpiresAt(Instant.now().plusSeconds(expiresIn - 60));
        account.setScopes(token.path("membership_id").asText(null));
        account.setStatus(ConnectedAccount.Status.LINKED);
        Map<String, Object> meta = new HashMap<>();
        meta.put("membershipType", membershipType);
        meta.put("bungieNetUserId", response.path("bungieNetUser").path("membershipId").asText(null));
        meta.put("crossSaveOverride", primary.path("crossSaveOverride").asInt(0));
        account.setMetadata(meta);
        accounts.save(account);
        states.delete(stored);
        String after = stored.getRedirectAfter() == null || stored.getRedirectAfter().isBlank()
                ? vyraid.getFrontendUrl() + "/settings/accounts?linked=destiny2"
                : stored.getRedirectAfter();
        return after;
    }

    public String accessToken(ConnectedAccount account) {
        String access = encryptor.decrypt(account.getAccessTokenEncrypted());
        if (account.getTokenExpiresAt() != null && account.getTokenExpiresAt().isAfter(Instant.now().plusSeconds(30))) {
            return access;
        }
        String refresh = encryptor.decrypt(account.getRefreshTokenEncrypted());
        if (refresh == null) {
            account.setStatus(ConnectedAccount.Status.EXPIRED);
            accounts.save(account);
            throw ApiException.unauthorized("La sesión de Bungie ha caducado. Vuelve a vincular la cuenta.");
        }
        JsonNode token = client.refresh(refresh);
        String newAccess = token.path("access_token").asText(null);
        String newRefresh = token.path("refresh_token").asText(refresh);
        long expiresIn = token.path("expires_in").asLong(3600);
        if (newAccess == null) {
            account.setStatus(ConnectedAccount.Status.EXPIRED);
            accounts.save(account);
            throw ApiException.unauthorized("No se pudo renovar el token de Bungie.");
        }
        account.setAccessTokenEncrypted(encryptor.encrypt(newAccess));
        account.setRefreshTokenEncrypted(encryptor.encrypt(newRefresh));
        account.setTokenExpiresAt(Instant.now().plusSeconds(expiresIn - 60));
        account.setStatus(ConnectedAccount.Status.LINKED);
        accounts.save(account);
        return newAccess;
    }

    private JsonNode pickPrimary(JsonNode response, JsonNode destinyMemberships) {
        String primaryId = response.path("primaryMembershipId").asText(null);
        JsonNode first = destinyMemberships.get(0);
        if (primaryId != null) {
            for (JsonNode node : destinyMemberships) {
                if (primaryId.equals(node.path("membershipId").asText())) {
                    return node;
                }
            }
        }
        for (JsonNode node : destinyMemberships) {
            if (node.path("crossSaveOverride").asInt(0) == node.path("membershipType").asInt()) {
                return node;
            }
        }
        return first;
    }

    private String randomState() {
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String platformName(int membershipType) {
        return switch (membershipType) {
            case 1 -> "xbox";
            case 2 -> "playstation";
            case 3 -> "steam";
            case 4 -> "battle.net";
            case 5 -> "stadia";
            case 6 -> "epic";
            case 10 -> "demon";
            default -> "unknown";
        };
    }

    public static String className(int classType) {
        return switch (classType) {
            case 0 -> "Titan";
            case 1 -> "Hunter";
            case 2 -> "Warlock";
            default -> "Unknown";
        };
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
