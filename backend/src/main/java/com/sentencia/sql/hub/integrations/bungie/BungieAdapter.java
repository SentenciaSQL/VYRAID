package com.sentencia.sql.hub.integrations.bungie;

import com.fasterxml.jackson.databind.JsonNode;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.games.Game;
import com.sentencia.sql.hub.integrations.GameAdapter;
import com.sentencia.sql.hub.integrations.GameCapability;
import com.sentencia.sql.hub.integrations.IntegrationReadiness;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.CharacterView;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.Metric;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedChallenge;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedEquipment;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedItem;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedMatch;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedProfile;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedRanking;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.StatisticSnapshot;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class BungieAdapter implements GameAdapter {

    static final String PROFILE_COMPONENTS = "100,200,201,202,205,300,102,900,1100";

    private final BungieProperties properties;
    private final BungieClient client;
    private final BungieOAuthService oauth;
    private final BungieManifestService manifest;

    public BungieAdapter(BungieProperties properties,
                         BungieClient client,
                         BungieOAuthService oauth,
                         BungieManifestService manifest) {
        this.properties = properties;
        this.client = client;
        this.oauth = oauth;
        this.manifest = manifest;
    }

    @Override
    public String gameId() {
        return "destiny2";
    }

    @Override
    public Set<GameCapability> capabilities() {
        return EnumSet.of(
                GameCapability.PROFILE,
                GameCapability.STATISTICS,
                GameCapability.INVENTORY,
                GameCapability.EQUIPMENT,
                GameCapability.MATCH_HISTORY,
                GameCapability.CHALLENGES,
                GameCapability.RANKING,
                GameCapability.CLAN,
                GameCapability.COMPARISON
        );
    }

    @Override
    public IntegrationReadiness readiness() {
        if (!properties.isConfigured()) {
            return IntegrationReadiness.needsCredentials(
                    "Configura BUNGIE_API_KEY, BUNGIE_CLIENT_ID y BUNGIE_CLIENT_SECRET. Crea una aplicación en https://www.bungie.net/en/Application");
        }
        return IntegrationReadiness.active("Destiny 2 está listo. La vinculación usa OAuth oficial de Bungie.");
    }

    @Override
    public NormalizedProfile fetchProfile(ConnectedAccount account) {
        JsonNode profile = loadProfile(account);
        JsonNode data = profile.path("profile").path("data");
        JsonNode userInfo = data.path("userInfo");
        String displayName = first(userInfo.path("bungieGlobalDisplayName").asText(null),
                userInfo.path("displayName").asText(account.getDisplayName()));
        List<CharacterView> characters = new ArrayList<>();
        JsonNode chars = profile.path("characters").path("data");
        chars.fields().forEachRemaining(entry -> {
            JsonNode c = entry.getValue();
            String emblem = c.path("emblemPath").asText("");
            characters.add(new CharacterView(
                    entry.getKey(),
                    BungieOAuthService.className(c.path("classType").asInt()),
                    c.path("light").asInt(),
                    emblem.isBlank() ? null : properties.getApiBase() + emblem,
                    Map.of(
                            "level", c.path("levelProgression").path("level").asInt(),
                            "raceType", c.path("raceType").asInt(),
                            "minutesPlayed", c.path("minutesPlayedTotal").asText()
                    )
            ));
        });
        Map<String, Object> extras = new HashMap<>();
        extras.put("dateLastPlayed", data.path("dateLastPlayed").asText(null));
        extras.put("versionsOwned", data.path("versionsOwned").asInt());
        extras.put("characterIds", jsonList(data.path("characterIds")));
        try {
            JsonNode groups = client.requireResponse(client.groupsForMember(membershipType(account), account.getExternalId(), token(account)));
            JsonNode results = groups.path("results");
            if (results.isArray() && !results.isEmpty()) {
                JsonNode group = results.get(0).path("group");
                extras.put("clan", Map.of(
                        "id", group.path("groupId").asText(),
                        "name", group.path("name").asText(),
                        "motto", group.path("motto").asText()
                ));
            }
        } catch (Exception ignored) {
            extras.put("clan", "unavailable");
        }
        return new NormalizedProfile(
                account.getExternalId(),
                displayName,
                account.getPlatform(),
                null,
                characters,
                extras,
                Map.of("bungieErrorStatus", "Success")
        );
    }

    @Override
    public List<StatisticSnapshot> fetchStatistics(ConnectedAccount account) {
        JsonNode stats = client.requireResponse(
                client.accountStats(membershipType(account), account.getExternalId(), token(account)));
        List<StatisticSnapshot> snapshots = new ArrayList<>();
        snapshots.add(fromMerged(stats.path("mergedAllCharacters").path("results").path("allPvE"), "pve"));
        snapshots.add(fromMerged(stats.path("mergedAllCharacters").path("results").path("allPvP"), "pvp"));
        snapshots.add(fromMerged(stats.path("mergedAllCharacters").path("merged").path("allTime"), "overall"));
        return snapshots.stream().filter(s -> !s.metrics().isEmpty()).toList();
    }

    @Override
    public List<NormalizedItem> fetchInventory(ConnectedAccount account) {
        JsonNode profile = loadProfile(account);
        List<NormalizedItem> items = new ArrayList<>();
        collectItems(profile.path("profileInventory").path("data").path("items"), "vault", null, false, items);
        JsonNode charInv = profile.path("characterInventories").path("data");
        charInv.fields().forEachRemaining(e ->
                collectItems(e.getValue().path("items"), "character", e.getKey(), false, items));
        JsonNode charEq = profile.path("characterEquipment").path("data");
        charEq.fields().forEachRemaining(e ->
                collectItems(e.getValue().path("items"), "equipment", e.getKey(), true, items));
        return items;
    }

    @Override
    public List<NormalizedEquipment> fetchEquipment(ConnectedAccount account) {
        JsonNode profile = loadProfile(account);
        List<NormalizedEquipment> equipment = new ArrayList<>();
        JsonNode charEq = profile.path("characterEquipment").path("data");
        charEq.fields().forEachRemaining(entry -> {
            JsonNode items = entry.getValue().path("items");
            if (items.isArray()) {
                for (JsonNode item : items) {
                    equipment.add(new NormalizedEquipment(
                            entry.getKey(),
                            "bucket:" + item.path("bucketHash").asText(),
                            item.path("itemInstanceId").asText(null),
                            Map.of("itemHash", unsigned(item.path("itemHash").asLong()))
                    ));
                }
            }
        });
        return equipment;
    }

    @Override
    public List<NormalizedMatch> fetchMatches(ConnectedAccount account, int page, int count) {
        JsonNode profile = loadProfile(account);
        JsonNode chars = profile.path("characters").path("data");
        List<NormalizedMatch> matches = new ArrayList<>();
        Iterator<String> ids = chars.fieldNames();
        while (ids.hasNext()) {
            String characterId = ids.next();
            JsonNode history = client.requireResponse(client.activityHistory(
                    membershipType(account), account.getExternalId(), characterId, token(account), page, count));
            JsonNode activities = history.path("activities");
            if (!activities.isArray()) {
                continue;
            }
            for (JsonNode activity : activities) {
                JsonNode values = activity.path("values");
                Instant started = parseInstant(activity.path("period").asText(null));
                String mode = activity.path("activityDetails").path("mode").asText("unknown");
                boolean completed = values.path("completed").path("basic").path("value").asDouble() > 0;
                boolean won = values.path("standing").path("basic").path("value").asDouble() == 0;
                String result = completed ? (won ? "WIN" : "LOSS") : "INCOMPLETE";
                int duration = (int) values.path("activityDurationSeconds").path("basic").path("value").asDouble();
                String instanceId = activity.path("activityDetails").path("instanceId").asText();
                matches.add(new NormalizedMatch(
                        instanceId,
                        mode,
                        started,
                        duration,
                        result,
                        List.of(
                                new Metric("kills", "Bajas", values.path("kills").path("basic").path("value").asDouble(), "count"),
                                new Metric("deaths", "Muertes", values.path("deaths").path("basic").path("value").asDouble(), "count"),
                                new Metric("assists", "Asistencias", values.path("assists").path("basic").path("value").asDouble(), "count"),
                                new Metric("score", "Puntuación", values.path("score").path("basic").path("value").asDouble(), "score")
                        ),
                        Map.of("characterId", characterId, "referenceId", activity.path("activityDetails").path("referenceId").asLong())
                ));
            }
        }
        return matches;
    }

    @Override
    public List<NormalizedChallenge> fetchChallenges(ConnectedAccount account) {
        JsonNode profile = loadProfile(account);
        List<NormalizedChallenge> challenges = new ArrayList<>();
        JsonNode progressions = profile.path("characterProgressions").path("data");
        progressions.fields().forEachRemaining(entry -> {
            JsonNode milestones = entry.getValue().path("milestones");
            milestones.fields().forEachRemaining(ms -> {
                JsonNode milestone = ms.getValue();
                JsonNode available = milestone.path("availableQuests");
                if (available.isArray()) {
                    for (JsonNode quest : available) {
                        JsonNode status = quest.path("status");
                        boolean completed = status.path("completed").asBoolean(false);
                        challenges.add(new NormalizedChallenge(
                                ms.getKey() + ":" + quest.path("questItemHash").asText(),
                                "Milestone " + ms.getKey(),
                                "Progreso de personaje " + entry.getKey(),
                                completed ? BigDecimal.ONE : BigDecimal.ZERO,
                                BigDecimal.ONE,
                                completed ? "COMPLETED" : "ACTIVE",
                                List.of(),
                                Map.of("characterId", entry.getKey(), "milestoneHash", ms.getKey())
                        ));
                    }
                } else {
                    challenges.add(new NormalizedChallenge(
                            ms.getKey(),
                            "Milestone " + ms.getKey(),
                            "Hito de Destiny 2",
                            BigDecimal.ZERO,
                            BigDecimal.ONE,
                            "ACTIVE",
                            List.of(),
                            Map.of("characterId", entry.getKey())
                    ));
                }
            });
        });
        return challenges;
    }

    @Override
    public NormalizedRanking fetchRanking(ConnectedAccount account) {
        List<StatisticSnapshot> stats = fetchStatistics(account);
        StatisticSnapshot pvp = stats.stream().filter(s -> "pvp".equals(s.mode())).findFirst()
                .orElse(new StatisticSnapshot("pvp", List.of(), Map.of()));
        return new NormalizedRanking("pvp", null, null, pvp.metrics(), Map.of("source", "GetHistoricalStatsForAccount"));
    }

    public JsonNode loadProfile(ConnectedAccount account) {
        return client.requireResponse(client.profile(
                membershipType(account),
                account.getExternalId(),
                token(account),
                PROFILE_COMPONENTS
        ));
    }

    private void collectItems(JsonNode array, String location, String characterId, boolean equipped, List<NormalizedItem> out) {
        if (!array.isArray()) {
            return;
        }
        for (JsonNode item : array) {
            long hash = unsigned(item.path("itemHash").asLong());
            BungieManifestService.ItemDef def = manifest.lookup(hash);
            String name = def == null ? "Item " + hash : def.name();
            String icon = def == null || def.icon().isBlank() ? null : properties.getApiBase() + def.icon();
            String type = def == null ? null : def.type();
            String tier = def == null ? null : def.tier();
            out.add(new NormalizedItem(
                    String.valueOf(hash),
                    item.path("itemInstanceId").asText(null),
                    characterId,
                    name,
                    type,
                    tier,
                    icon,
                    item.path("quantity").asInt(1),
                    location,
                    equipped,
                    Map.of("bucketHash", item.path("bucketHash").asLong(), "state", item.path("state").asInt()),
                    Map.of("itemHash", hash)
            ));
        }
    }

    private StatisticSnapshot fromMerged(JsonNode node, String mode) {
        List<Metric> metrics = new ArrayList<>();
        addMetric(metrics, node, "kills", "Bajas", "count");
        addMetric(metrics, node, "deaths", "Muertes", "count");
        addMetric(metrics, node, "assists", "Asistencias", "count");
        addMetric(metrics, node, "killsDeathsRatio", "K/D", "ratio");
        addMetric(metrics, node, "activitiesCleared", "Actividades", "count");
        addMetric(metrics, node, "activitiesEntered", "Partidas", "count");
        addMetric(metrics, node, "secondsPlayed", "Tiempo jugado", "seconds");
        addMetric(metrics, node, "winLossRatio", "Ratio victorias", "ratio");
        addMetric(metrics, node, "opponentsDefeated", "Rivales derrotados", "count");
        addMetric(metrics, node, "precisionKills", "Bajas de precisión", "count");
        return new StatisticSnapshot(mode, metrics, Map.of("mode", mode));
    }

    private void addMetric(List<Metric> metrics, JsonNode node, String key, String label, String unit) {
        JsonNode value = node.path(key).path("basic").path("value");
        if (!value.isMissingNode() && !value.isNull()) {
            metrics.add(new Metric(key, label, value.asDouble(), unit));
        }
    }

    private String token(ConnectedAccount account) {
        return oauth.accessToken(account);
    }

    private int membershipType(ConnectedAccount account) {
        Object raw = account.getMetadata() == null ? null : account.getMetadata().get("membershipType");
        if (raw instanceof Number n) {
            return n.intValue();
        }
        if (raw != null) {
            return Integer.parseInt(raw.toString());
        }
        return 3;
    }

    private static long unsigned(long value) {
        return value < 0 ? value & 0xFFFFFFFFL : value;
    }

    private static Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Instant.parse(value);
    }

    private static List<String> jsonList(JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node.isArray()) {
            node.forEach(n -> list.add(n.asText()));
        }
        return list;
    }

    private static String first(String a, String b) {
        return a == null || a.isBlank() ? b : a;
    }
}
