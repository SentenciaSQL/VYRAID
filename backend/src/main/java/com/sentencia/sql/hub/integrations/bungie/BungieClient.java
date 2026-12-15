package com.sentencia.sql.hub.integrations.bungie;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.infrastructure.ratelimit.ProviderRateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * Official Bungie.net Platform client.
 * Endpoints: https://bungie-net.github.io/multi/
 */
@Component
public class BungieClient {

    private static final Logger log = LoggerFactory.getLogger(BungieClient.class);

    private final BungieProperties properties;
    private final RestClient rest;
    private final ObjectMapper mapper;
    private final ProviderRateLimiter rateLimiter;

    public BungieClient(BungieProperties properties,
                        RestClient.Builder builder,
                        ObjectMapper mapper,
                        ProviderRateLimiter rateLimiter) {
        this.properties = properties;
        this.mapper = mapper;
        this.rateLimiter = rateLimiter;
        this.rest = builder.baseUrl(properties.getPlatformBase()).build();
    }

    public JsonNode get(String path, String accessToken, Map<String, ?> query) {
        acquire();
        try {
            var spec = rest.get().uri(uri -> {
                var b = uri.path(path);
                if (query != null) {
                    query.forEach((k, v) -> {
                        if (v != null) {
                            b.queryParam(k, v);
                        }
                    });
                }
                return b.build();
            });
            spec = spec.header("X-API-Key", properties.getApiKey());
            if (accessToken != null) {
                spec = spec.header("Authorization", "Bearer " + accessToken);
            }
            String body = spec.retrieve().body(String.class);
            return parse(body);
        } catch (RestClientResponseException e) {
            log.warn("Bungie GET {} failed: {}", path, e.getStatusCode());
            throw mapError(e);
        }
    }

    public JsonNode postForm(String path, MultiValueMap<String, String> form) {
        acquire();
        try {
            String body = rest.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .header("X-API-Key", properties.getApiKey())
                    .body(form)
                    .retrieve()
                    .body(String.class);
            return mapper.readTree(body);
        } catch (RestClientResponseException e) {
            throw mapError(e);
        } catch (Exception e) {
            throw ApiException.unavailable("BUNGIE_ERROR", "No se pudo contactar con Bungie.");
        }
    }

    public JsonNode exchangeCode(String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("client_id", properties.getClientId());
        form.add("client_secret", properties.getClientSecret());
        return postForm("/App/OAuth/token/", form);
    }

    public JsonNode refresh(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", refreshToken);
        form.add("client_id", properties.getClientId());
        form.add("client_secret", properties.getClientSecret());
        return postForm("/App/OAuth/token/", form);
    }

    public JsonNode memberships(String accessToken) {
        return get("/User/GetMembershipsForCurrentUser/", accessToken, Map.of());
    }

    public JsonNode profile(int membershipType, String membershipId, String accessToken, String components) {
        return get("/Destiny2/" + membershipType + "/Profile/" + membershipId + "/", accessToken,
                Map.of("components", components));
    }

    public JsonNode accountStats(int membershipType, String membershipId, String accessToken) {
        return get("/Destiny2/" + membershipType + "/Account/" + membershipId + "/Stats/", accessToken, Map.of());
    }

    public JsonNode activityHistory(int membershipType, String membershipId, String characterId,
                                    String accessToken, int page, int count) {
        return get("/Destiny2/" + membershipType + "/Account/" + membershipId + "/Character/" + characterId
                        + "/Stats/Activities/",
                accessToken,
                Map.of("page", page, "count", count, "mode", "None"));
    }

    public JsonNode groupsForMember(int membershipType, String membershipId, String accessToken) {
        return get("/GroupV2/User/" + membershipType + "/" + membershipId + "/0/1/", accessToken, Map.of());
    }

    public JsonNode manifest() {
        return get("/Destiny2/Manifest/", null, Map.of());
    }

    public JsonNode downloadJson(String url) {
        acquire();
        try {
            String body = RestClient.create().get().uri(url).retrieve().body(String.class);
            return mapper.readTree(body);
        } catch (Exception e) {
            throw ApiException.unavailable("BUNGIE_MANIFEST", "No se pudo descargar el manifiesto de Destiny 2.");
        }
    }

    public Optional<String> responseMessage(JsonNode root) {
        if (root.has("Message")) {
            return Optional.ofNullable(root.path("Message").asText(null));
        }
        return Optional.empty();
    }

    public JsonNode requireResponse(JsonNode root) {
        int code = root.path("ErrorCode").asInt(1);
        if (code != 1) {
            String message = root.path("Message").asText("Error de Bungie.");
            throw ApiException.unavailable("BUNGIE_" + code, message);
        }
        return root.path("Response");
    }

    private JsonNode parse(String body) {
        try {
            return mapper.readTree(body);
        } catch (Exception e) {
            throw ApiException.unavailable("BUNGIE_PARSE", "Respuesta inválida de Bungie.");
        }
    }

    private void acquire() {
        if (!rateLimiter.tryAcquire("bungie", 20, Duration.ofSeconds(1))) {
            throw ApiException.unavailable("RATE_LIMIT", "Límite de consultas de Bungie alcanzado. Inténtalo en unos segundos.");
        }
    }

    private ApiException mapError(RestClientResponseException e) {
        if (e.getStatusCode().value() == 401) {
            return ApiException.unauthorized("El token de Bungie no es válido o ha caducado.");
        }
        if (e.getStatusCode().value() == 429) {
            return ApiException.unavailable("RATE_LIMIT", "Bungie ha limitado las consultas.");
        }
        return new ApiException(HttpStatus.BAD_GATEWAY, "BUNGIE_ERROR", "Bungie respondió " + e.getStatusCode().value() + ".");
    }
}
