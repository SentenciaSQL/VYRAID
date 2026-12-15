package com.sentencia.sql.hub.profiles;

import com.sentencia.sql.hub.challenges.Challenge;
import com.sentencia.sql.hub.challenges.ChallengeRepository;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountRepository;
import com.sentencia.sql.hub.connectedaccounts.dto.ConnectedAccountDtos.ConnectedAccountResponse;
import com.sentencia.sql.hub.games.GameCatalogService;
import com.sentencia.sql.hub.games.dto.GameDtos.GameResponse;
import com.sentencia.sql.hub.infrastructure.security.UserPrincipal;
import com.sentencia.sql.hub.matches.Match;
import com.sentencia.sql.hub.matches.MatchRepository;
import com.sentencia.sql.hub.statistics.PlayerStatistics;
import com.sentencia.sql.hub.statistics.PlayerStatisticsRepository;
import com.sentencia.sql.hub.synchronization.SyncHistory;
import com.sentencia.sql.hub.synchronization.SyncHistoryRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard")
public class DashboardController {

    private final ConnectedAccountRepository accounts;
    private final PlayerProfileRepository profiles;
    private final PlayerStatisticsRepository statistics;
    private final MatchRepository matches;
    private final ChallengeRepository challenges;
    private final SyncHistoryRepository syncHistory;
    private final GameCatalogService games;

    public DashboardController(ConnectedAccountRepository accounts,
                               PlayerProfileRepository profiles,
                               PlayerStatisticsRepository statistics,
                               MatchRepository matches,
                               ChallengeRepository challenges,
                               SyncHistoryRepository syncHistory,
                               GameCatalogService games) {
        this.accounts = accounts;
        this.profiles = profiles;
        this.statistics = statistics;
        this.matches = matches;
        this.challenges = challenges;
        this.syncHistory = syncHistory;
        this.games = games;
    }

    @GetMapping
    @Operation(summary = "Resumen del jugador a partir de datos sincronizados")
    public Map<String, Object> dashboard(@AuthenticationPrincipal UserPrincipal principal) {
        List<ConnectedAccount> linked = accounts.findByUserId(principal.id());
        List<Map<String, Object>> accountCards = new ArrayList<>();
        List<Match> recentMatches = new ArrayList<>();
        List<Challenge> pending = new ArrayList<>();
        List<Map<String, Object>> highlighted = new ArrayList<>();
        for (ConnectedAccount account : linked) {
            Map<String, Object> card = new HashMap<>();
            card.put("account", ConnectedAccountResponse.from(account));
            profiles.findByConnectedAccountId(account.getId()).ifPresent(p -> card.put("profile", p));
            statistics.findByConnectedAccountIdOrderBySnapshotAtDesc(account.getId()).stream().findFirst()
                    .ifPresent(s -> {
                        card.put("latestStats", s);
                        highlighted.add(Map.of(
                                "gameId", account.getGame().getId(),
                                "gameName", account.getGame().getName(),
                                "syncedAt", s.getSnapshotAt(),
                                "metrics", s.getMetrics()
                        ));
                    });
            syncHistory.findFirstByConnectedAccountIdOrderByStartedAtDesc(account.getId())
                    .ifPresent(h -> card.put("lastSync", h));
            recentMatches.addAll(matches.findByConnectedAccountIdOrderByStartedAtDesc(account.getId(), PageRequest.of(0, 5)).getContent());
            pending.addAll(challenges.findByConnectedAccountId(account.getId()).stream()
                    .filter(c -> "ACTIVE".equalsIgnoreCase(c.getStatus()))
                    .limit(8)
                    .toList());
            accountCards.add(card);
        }
        List<GameResponse> catalog = games.list();
        Map<String, Object> payload = new HashMap<>();
        payload.put("connectedAccounts", accountCards);
        payload.put("highlightedStats", highlighted);
        payload.put("recentMatches", recentMatches.stream().limit(10).toList());
        payload.put("pendingChallenges", pending.stream().limit(12).toList());
        payload.put("catalog", catalog);
        payload.put("needsSetup", catalog.stream().filter(g -> !g.configured()).toList());
        return payload;
    }
}
