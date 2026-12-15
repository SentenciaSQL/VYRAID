package com.sentencia.sql.hub.integrations.riot;

import com.fasterxml.jackson.databind.JsonNode;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.integrations.GameAdapter;
import com.sentencia.sql.hub.integrations.GameCapability;
import com.sentencia.sql.hub.integrations.IntegrationReadiness;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.Metric;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedMatch;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedProfile;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedRanking;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.StatisticSnapshot;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class LeagueOfLegendsAdapter implements GameAdapter {

    private final RiotProperties properties;
    private final RiotClient client;

    public LeagueOfLegendsAdapter(RiotProperties properties, RiotClient client) {
        this.properties = properties;
        this.client = client;
    }

    @Override
    public String gameId() {
        return "league-of-legends";
    }

    @Override
    public Set<GameCapability> capabilities() {
        return EnumSet.of(
                GameCapability.PROFILE,
                GameCapability.STATISTICS,
                GameCapability.MATCH_HISTORY,
                GameCapability.RANKING,
                GameCapability.COMPARISON
        );
    }

    @Override
    public IntegrationReadiness readiness() {
        if (!properties.isConfigured()) {
            return IntegrationReadiness.needsCredentials(
                    "Configura RIOT_API_KEY. Un producto de terceros en producción requiere Riot Sign On y aprobación. Una clave de desarrollo cubre datos públicos con límites estrictos.");
        }
        return IntegrationReadiness.active(
                "League of Legends usa endpoints públicos oficiales. La vinculación actual identifica al invocador por Riot ID; no sustituye Riot Sign On.");
    }

    @Override
    public NormalizedProfile fetchProfile(ConnectedAccount account) {
        JsonNode summoner = client.summonerByPuuid(account.getExternalId());
        return new NormalizedProfile(
                account.getExternalId(),
                account.getDisplayName(),
                account.getPlatform() == null ? properties.getDefaultPlatform() : account.getPlatform(),
                null,
                List.of(),
                Map.of(
                        "summonerLevel", summoner.path("summonerLevel").asInt(),
                        "profileIconId", summoner.path("profileIconId").asInt()
                ),
                Map.of("id", summoner.path("id").asText())
        );
    }

    @Override
    public List<StatisticSnapshot> fetchStatistics(ConnectedAccount account) {
        JsonNode entries = client.leagueByPuuid(account.getExternalId());
        List<Metric> metrics = new ArrayList<>();
        int wins = 0;
        int losses = 0;
        if (entries.isArray()) {
            for (JsonNode entry : entries) {
                wins += entry.path("wins").asInt();
                losses += entry.path("losses").asInt();
            }
        }
        metrics.add(new Metric("wins", "Victorias", wins, "count"));
        metrics.add(new Metric("losses", "Derrotas", losses, "count"));
        if (wins + losses > 0) {
            metrics.add(new Metric("winRate", "Winrate", (wins * 100.0) / (wins + losses), "percent"));
        }
        return List.of(new StatisticSnapshot("ranked", metrics, Map.of("queues", entries)));
    }

    @Override
    public List<NormalizedMatch> fetchMatches(ConnectedAccount account, int page, int count) {
        int start = page * count;
        JsonNode ids = client.matchIds(account.getExternalId(), start, Math.min(count, 20));
        List<NormalizedMatch> matches = new ArrayList<>();
        if (!ids.isArray()) {
            return matches;
        }
        for (JsonNode idNode : ids) {
            String matchId = idNode.asText();
            JsonNode match = client.match(matchId);
            JsonNode info = match.path("info");
            JsonNode participant = findParticipant(info.path("participants"), account.getExternalId());
            boolean win = participant.path("win").asBoolean(false);
            matches.add(new NormalizedMatch(
                    matchId,
                    info.path("queueId").asText(),
                    Instant.ofEpochMilli(info.path("gameStartTimestamp").asLong()),
                    info.path("gameDuration").asInt(),
                    win ? "WIN" : "LOSS",
                    List.of(
                            new Metric("kills", "Bajas", participant.path("kills").asInt(), "count"),
                            new Metric("deaths", "Muertes", participant.path("deaths").asInt(), "count"),
                            new Metric("assists", "Asistencias", participant.path("assists").asInt(), "count"),
                            new Metric("champion", "Campeón", participant.path("championName").asText(), "name")
                    ),
                    Map.of("queueId", info.path("queueId").asInt())
            ));
        }
        return matches;
    }

    @Override
    public NormalizedRanking fetchRanking(ConnectedAccount account) {
        JsonNode entries = client.leagueByPuuid(account.getExternalId());
        if (!entries.isArray() || entries.isEmpty()) {
            return new NormalizedRanking("ranked", "UNRANKED", null, List.of(), Map.of());
        }
        JsonNode solo = entries.get(0);
        for (JsonNode entry : entries) {
            if ("RANKED_SOLO_5x5".equals(entry.path("queueType").asText())) {
                solo = entry;
            }
        }
        String rank = solo.path("tier").asText() + " " + solo.path("rank").asText();
        return new NormalizedRanking(
                solo.path("queueType").asText(),
                rank.trim(),
                solo.path("leaguePoints").asInt(),
                List.of(
                        new Metric("wins", "Victorias", solo.path("wins").asInt(), "count"),
                        new Metric("losses", "Derrotas", solo.path("losses").asInt(), "count"),
                        new Metric("lp", "LP", solo.path("leaguePoints").asInt(), "lp")
                ),
                Map.of("queueType", solo.path("queueType").asText())
        );
    }

    private JsonNode findParticipant(JsonNode participants, String puuid) {
        if (participants.isArray()) {
            for (JsonNode p : participants) {
                if (puuid.equals(p.path("puuid").asText())) {
                    return p;
                }
            }
        }
        return participants.isArray() && !participants.isEmpty() ? participants.get(0) : participants;
    }
}
