package com.sentencia.sql.hub.integrations.steam;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.infrastructure.ratelimit.ProviderRateLimiter;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.Map;

@Component
public class SteamClient {

    private final SteamProperties properties;
    private final RestClient rest;
    private final ObjectMapper mapper;
    private final ProviderRateLimiter rateLimiter;

    public SteamClient(SteamProperties properties, RestClient.Builder builder, ObjectMapper mapper, ProviderRateLimiter rateLimiter) {
        this.properties = properties;
        this.mapper = mapper;
        this.rateLimiter = rateLimiter;
        this.rest = builder.baseUrl(properties.getApiBase()).build();
    }

    public JsonNode getPlayerSummaries(String steamId) {
        return get("/ISteamUser/GetPlayerSummaries/v2/", Map.of("key", properties.getApiKey(), "steamids", steamId));
    }

    public JsonNode resolveVanity(String vanity) {
        return get("/ISteamUser/ResolveVanityURL/v1/", Map.of("key", properties.getApiKey(), "vanityurl", vanity));
    }

    public JsonNode getOwnedGames(String steamId) {
        return get("/IPlayerService/GetOwnedGames/v1/", Map.of(
                "key", properties.getApiKey(),
                "steamid", steamId,
                "include_appinfo", "true",
                "include_played_free_games", "true"
        ));
    }

    public JsonNode getAchievements(String steamId, int appId) {
        return get("/ISteamUserStats/GetPlayerAchievements/v1/", Map.of(
                "key", properties.getApiKey(),
                "steamid", steamId,
                "appid", String.valueOf(appId)
        ));
    }

    public JsonNode getUserStatsForGame(String steamId, int appId) {
        return get("/ISteamUserStats/GetUserStatsForGame/v2/", Map.of(
                "key", properties.getApiKey(),
                "steamid", steamId,
                "appid", String.valueOf(appId)
        ));
    }

    public boolean verifyOpenId(Map<String, String> params) {
        acquire();
        try {
            var spec = RestClient.create().post()
                    .uri("https://steamcommunity.com/openid/login")
                    .contentType(org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED);
            org.springframework.util.LinkedMultiValueMap<String, String> form = new org.springframework.util.LinkedMultiValueMap<>();
            params.forEach((k, v) -> form.add(k, "openid.mode".equals(k) ? "check_authentication" : v));
            String body = spec.body(form).retrieve().body(String.class);
            return body != null && body.contains("is_valid:true");
        } catch (Exception e) {
            throw ApiException.unavailable("STEAM_OPENID", "No se pudo verificar OpenID de Steam.");
        }
    }

    private JsonNode get(String path, Map<String, String> query) {
        acquire();
        try {
            String body = rest.get().uri(uri -> {
                var b = uri.path(path);
                query.forEach(b::queryParam);
                return b.build();
            }).retrieve().body(String.class);
            return mapper.readTree(body);
        } catch (RestClientResponseException e) {
            throw ApiException.unavailable("STEAM_ERROR", "Steam respondió " + e.getStatusCode().value() + ".");
        } catch (Exception e) {
            throw ApiException.unavailable("STEAM_ERROR", "No se pudo consultar la Steam Web API.");
        }
    }

    private void acquire() {
        if (!rateLimiter.tryAcquire("steam", 10, Duration.ofSeconds(1))) {
            throw ApiException.unavailable("RATE_LIMIT", "Límite de consultas de Steam alcanzado.");
        }
    }
}
