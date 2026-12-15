package com.sentencia.sql.hub.integrations.riot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.infrastructure.ratelimit.ProviderRateLimiter;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;

@Component
public class RiotClient {

    private final RiotProperties properties;
    private final RestClient.Builder builder;
    private final ObjectMapper mapper;
    private final ProviderRateLimiter rateLimiter;

    public RiotClient(RiotProperties properties, RestClient.Builder builder, ObjectMapper mapper, ProviderRateLimiter rateLimiter) {
        this.properties = properties;
        this.builder = builder;
        this.mapper = mapper;
        this.rateLimiter = rateLimiter;
    }

    public JsonNode accountByRiotId(String gameName, String tagLine) {
        return get("https://" + properties.getDefaultRegion() + ".api.riotgames.com",
                "/riot/account/v1/accounts/by-riot-id/" + enc(gameName) + "/" + enc(tagLine));
    }

    public JsonNode summonerByPuuid(String puuid) {
        return get("https://" + properties.getDefaultPlatform() + ".api.riotgames.com",
                "/lol/summoner/v4/summoners/by-puuid/" + puuid);
    }

    public JsonNode leagueByPuuid(String puuid) {
        return get("https://" + properties.getDefaultPlatform() + ".api.riotgames.com",
                "/lol/league/v4/entries/by-puuid/" + puuid);
    }

    public JsonNode matchIds(String puuid, int start, int count) {
        return get("https://" + properties.getDefaultRegion() + ".api.riotgames.com",
                "/lol/match/v5/matches/by-puuid/" + puuid + "/ids?start=" + start + "&count=" + count);
    }

    public JsonNode match(String matchId) {
        return get("https://" + properties.getDefaultRegion() + ".api.riotgames.com",
                "/lol/match/v5/matches/" + matchId);
    }

    private JsonNode get(String host, String path) {
        if (!properties.isConfigured()) {
            throw ApiException.unavailable("RIOT_NOT_CONFIGURED", "Configura RIOT_API_KEY.");
        }
        if (!rateLimiter.tryAcquire("riot", 20, Duration.ofSeconds(1))) {
            throw ApiException.unavailable("RATE_LIMIT", "Límite de consultas de Riot alcanzado.");
        }
        try {
            String body = builder.build().get()
                    .uri(host + path)
                    .header("X-Riot-Token", properties.getApiKey())
                    .retrieve()
                    .body(String.class);
            return mapper.readTree(body);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                throw ApiException.notFound("Riot no encontró ese invocador.");
            }
            if (e.getStatusCode().value() == 403) {
                throw ApiException.unavailable("RIOT_FORBIDDEN", "La clave de Riot fue rechazada. Revisa permisos y caducidad.");
            }
            throw ApiException.unavailable("RIOT_ERROR", "Riot respondió " + e.getStatusCode().value() + ".");
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw ApiException.unavailable("RIOT_ERROR", "No se pudo consultar la API de Riot.");
        }
    }

    private String enc(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }
}
