package com.sentencia.sql.hub.integrations.riot;

import com.fasterxml.jackson.databind.JsonNode;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountRepository;
import com.sentencia.sql.hub.games.Game;
import com.sentencia.sql.hub.games.GameRepository;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.users.User;
import com.sentencia.sql.hub.users.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class LeagueLinkService {

    private final RiotProperties properties;
    private final RiotClient client;
    private final ConnectedAccountRepository accounts;
    private final GameRepository games;
    private final UserRepository users;

    public LeagueLinkService(RiotProperties properties,
                             RiotClient client,
                             ConnectedAccountRepository accounts,
                             GameRepository games,
                             UserRepository users) {
        this.properties = properties;
        this.client = client;
        this.accounts = accounts;
        this.games = games;
        this.users = users;
    }

    @Transactional
    public ConnectedAccount link(UUID userId, String riotId) {
        if (!properties.isConfigured()) {
            throw ApiException.unavailable("RIOT_NOT_CONFIGURED",
                    "League of Legends no está activo. Configura RIOT_API_KEY. Un producto de terceros en producción requiere Riot Sign On.");
        }
        String[] parts = riotId.split("#", 2);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            throw ApiException.badRequest("RIOT_ID", "Usa el formato Nombre#TAG.");
        }
        JsonNode account = client.accountByRiotId(parts[0].trim(), parts[1].trim());
        String puuid = account.path("puuid").asText();
        String display = account.path("gameName").asText() + "#" + account.path("tagLine").asText();
        Game game = games.findById("league-of-legends").orElseThrow();
        User user = users.findById(userId).orElseThrow();
        ConnectedAccount entity = accounts.findByUserIdAndGameIdAndExternalId(userId, "league-of-legends", puuid)
                .orElseGet(ConnectedAccount::new);
        entity.setUser(user);
        entity.setGame(game);
        entity.setProvider("riot");
        entity.setPlatform(properties.getDefaultPlatform());
        entity.setExternalId(puuid);
        entity.setDisplayName(display);
        entity.setStatus(ConnectedAccount.Status.LINKED);
        entity.setMetadata(Map.of(
                "gameName", account.path("gameName").asText(),
                "tagLine", account.path("tagLine").asText(),
                "region", properties.getDefaultRegion(),
                "ownership", "public-lookup"
        ));
        return accounts.save(entity);
    }
}
