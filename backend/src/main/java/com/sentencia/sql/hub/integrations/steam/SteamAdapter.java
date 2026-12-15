package com.sentencia.sql.hub.integrations.steam;

import com.fasterxml.jackson.databind.JsonNode;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.integrations.GameAdapter;
import com.sentencia.sql.hub.integrations.GameCapability;
import com.sentencia.sql.hub.integrations.IntegrationReadiness;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.Metric;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedItem;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedProfile;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.StatisticSnapshot;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class SteamAdapter implements GameAdapter {

    private final SteamProperties properties;
    private final SteamClient client;

    public SteamAdapter(SteamProperties properties, SteamClient client) {
        this.properties = properties;
        this.client = client;
    }

    @Override
    public String gameId() {
        return "steam";
    }

    @Override
    public Set<GameCapability> capabilities() {
        return EnumSet.of(GameCapability.PROFILE, GameCapability.STATISTICS, GameCapability.INVENTORY);
    }

    @Override
    public IntegrationReadiness readiness() {
        if (!properties.isConfigured()) {
            return IntegrationReadiness.needsCredentials(
                    "Configura STEAM_API_KEY. Obtén una clave en https://steamcommunity.com/dev/apikey");
        }
        return IntegrationReadiness.active("Steam consulta únicamente perfiles y estadísticas públicas.");
    }

    @Override
    public NormalizedProfile fetchProfile(ConnectedAccount account) {
        JsonNode root = client.getPlayerSummaries(account.getExternalId());
        JsonNode players = root.path("response").path("players");
        if (!players.isArray() || players.isEmpty()) {
            return new NormalizedProfile(account.getExternalId(), account.getDisplayName(), "pc", null, List.of(),
                    Map.of("privacy", "hidden"), Map.of());
        }
        JsonNode player = players.get(0);
        int visibility = player.path("communityvisibilitystate").asInt();
        Map<String, Object> extras = Map.of(
                "visibility", visibility,
                "personaState", player.path("personastate").asInt(),
                "profileUrl", player.path("profileurl").asText(),
                "country", player.path("loccountrycode").asText("")
        );
        return new NormalizedProfile(
                player.path("steamid").asText(),
                player.path("personaname").asText(account.getDisplayName()),
                "pc",
                player.path("avatarfull").asText(null),
                List.of(),
                extras,
                Map.of("communityvisibilitystate", visibility)
        );
    }

    @Override
    public List<StatisticSnapshot> fetchStatistics(ConnectedAccount account) {
        JsonNode owned = client.getOwnedGames(account.getExternalId());
        JsonNode response = owned.path("response");
        if (response.isMissingNode() || response.path("game_count").isMissingNode()) {
            return List.of(new StatisticSnapshot("overall", List.of(), Map.of(
                    "privacy", "El inventario de juegos no es público."
            )));
        }
        int count = response.path("game_count").asInt();
        long playtime = 0;
        JsonNode games = response.path("games");
        if (games.isArray()) {
            for (JsonNode game : games) {
                playtime += game.path("playtime_forever").asLong();
            }
        }
        return List.of(new StatisticSnapshot("overall", List.of(
                new Metric("gamesOwned", "Juegos", count, "count"),
                new Metric("playtimeMinutes", "Minutos jugados", playtime, "minutes")
        ), Map.of("source", "GetOwnedGames")));
    }

    @Override
    public List<NormalizedItem> fetchInventory(ConnectedAccount account) {
        JsonNode owned = client.getOwnedGames(account.getExternalId());
        JsonNode games = owned.path("response").path("games");
        if (!games.isArray()) {
            return List.of();
        }
        List<NormalizedItem> items = new ArrayList<>();
        for (JsonNode game : games) {
            int appId = game.path("appid").asInt();
            String icon = game.path("img_icon_url").asText("");
            String iconUrl = icon.isBlank() ? null
                    : "https://media.steampowered.com/steamcommunity/public/images/apps/" + appId + "/" + icon + ".jpg";
            items.add(new NormalizedItem(
                    String.valueOf(appId),
                    null,
                    null,
                    game.path("name").asText("App " + appId),
                    "game",
                    null,
                    iconUrl,
                    1,
                    "library",
                    false,
                    Map.of("playtimeForever", game.path("playtime_forever").asInt()),
                    Map.of("appid", appId)
            ));
        }
        return items;
    }
}
