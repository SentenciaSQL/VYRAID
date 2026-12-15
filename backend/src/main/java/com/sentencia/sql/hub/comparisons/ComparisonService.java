package com.sentencia.sql.hub.comparisons;

import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountRepository;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.integrations.GameAdapter;
import com.sentencia.sql.hub.integrations.GameAdapterRegistry;
import com.sentencia.sql.hub.integrations.GameCapability;
import com.sentencia.sql.hub.statistics.PlayerStatistics;
import com.sentencia.sql.hub.statistics.PlayerStatisticsRepository;
import com.sentencia.sql.hub.users.UserPreferences;
import com.sentencia.sql.hub.users.UserPreferencesRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ComparisonService {

    private final ConnectedAccountRepository accounts;
    private final PlayerStatisticsRepository statistics;
    private final PlayerComparisonRepository comparisons;
    private final GameAdapterRegistry adapters;
    private final UserPreferencesRepository preferences;

    public ComparisonService(ConnectedAccountRepository accounts,
                             PlayerStatisticsRepository statistics,
                             PlayerComparisonRepository comparisons,
                             GameAdapterRegistry adapters,
                             UserPreferencesRepository preferences) {
        this.accounts = accounts;
        this.statistics = statistics;
        this.comparisons = comparisons;
        this.adapters = adapters;
        this.preferences = preferences;
    }

    @Transactional
    public PlayerComparison compare(UUID userId, UUID leftAccountId, String rightIdentifier, String mode) {
        ConnectedAccount left = accounts.findByIdAndUserId(leftAccountId, userId)
                .orElseThrow(() -> ApiException.notFound("Cuenta propia no encontrada."));
        GameAdapter adapter = adapters.require(left.getGame().getId());
        if (!adapter.supports(GameCapability.COMPARISON) && !adapter.supports(GameCapability.STATISTICS)) {
            throw ApiException.badRequest("CAPABILITY_UNSUPPORTED", "Este videojuego no admite comparación.");
        }
        String resolvedMode = mode == null || mode.isBlank() ? "overall" : mode;
        PlayerStatistics leftStats = statistics
                .findFirstByConnectedAccountIdAndModeOrderBySnapshotAtDesc(left.getId(), resolvedMode)
                .or(() -> statistics.findByConnectedAccountIdOrderBySnapshotAtDesc(left.getId()).stream().findFirst())
                .orElseThrow(() -> ApiException.notFound("Sincroniza estadísticas antes de comparar."));

        ConnectedAccount right = accounts.findByUserId(userId).stream()
                .filter(a -> a.getGame().getId().equals(left.getGame().getId()))
                .filter(a -> rightIdentifier.equalsIgnoreCase(a.getDisplayName())
                        || rightIdentifier.equals(a.getExternalId())
                        || rightIdentifier.equals(a.getId().toString()))
                .findFirst()
                .or(() -> findPublicPeer(left.getGame().getId(), rightIdentifier))
                .orElse(null);

        Map<String, Object> result = new HashMap<>();
        result.put("gameId", left.getGame().getId());
        result.put("mode", resolvedMode);
        result.put("left", snapshot(left, leftStats));
        if (right == null) {
            result.put("right", Map.of(
                    "identifier", rightIdentifier,
                    "available", false,
                    "reason", "No hay datos autorizados o públicos sincronizados para ese jugador en VYRAID."
            ));
            result.put("metrics", List.of());
        } else {
            if (!right.getUser().getId().equals(userId)) {
                UserPreferences prefs = preferences.findById(right.getUser().getId())
                        .orElse(UserPreferences.defaults(right.getUser().getId()));
                if (prefs.getProfileVisibility() == UserPreferences.ProfileVisibility.PRIVATE) {
                    throw ApiException.forbidden("Ese perfil es privado.");
                }
            }
            PlayerStatistics rightStats = statistics
                    .findFirstByConnectedAccountIdAndModeOrderBySnapshotAtDesc(right.getId(), resolvedMode)
                    .or(() -> statistics.findByConnectedAccountIdOrderBySnapshotAtDesc(right.getId()).stream().findFirst())
                    .orElseThrow(() -> ApiException.notFound("El otro jugador no tiene estadísticas sincronizadas para esa modalidad."));
            result.put("right", snapshot(right, rightStats));
            result.put("metrics", compatibleMetrics(leftStats.getMetrics(), rightStats.getMetrics()));
        }

        PlayerComparison comparison = new PlayerComparison();
        comparison.setRequesterUserId(userId);
        comparison.setGameId(left.getGame().getId());
        comparison.setMode(resolvedMode);
        comparison.setLeftAccountId(left.getId());
        comparison.setRightIdentifier(rightIdentifier);
        comparison.setRightAccountId(right == null ? null : right.getId());
        comparison.setResult(result);
        return comparisons.save(comparison);
    }

    private java.util.Optional<ConnectedAccount> findPublicPeer(String gameId, String identifier) {
        return accounts.findAll().stream()
                .filter(a -> a.getGame().getId().equals(gameId))
                .filter(a -> identifier.equalsIgnoreCase(a.getDisplayName()) || identifier.equals(a.getExternalId()))
                .filter(a -> {
                    UserPreferences prefs = preferences.findById(a.getUser().getId())
                            .orElse(UserPreferences.defaults(a.getUser().getId()));
                    return prefs.getProfileVisibility() == UserPreferences.ProfileVisibility.PUBLIC;
                })
                .findFirst();
    }

    private Map<String, Object> snapshot(ConnectedAccount account, PlayerStatistics stats) {
        return Map.of(
                "accountId", account.getId().toString(),
                "displayName", account.getDisplayName() == null ? "" : account.getDisplayName(),
                "externalId", account.getExternalId(),
                "syncedAt", stats.getSnapshotAt().toString(),
                "metrics", stats.getMetrics()
        );
    }

    private List<Map<String, Object>> compatibleMetrics(List<Map<String, Object>> left, List<Map<String, Object>> right) {
        Set<String> keys = new LinkedHashSet<>();
        left.forEach(m -> {
            if (m.get("key") != null) {
                keys.add(m.get("key").toString());
            }
        });
        Set<String> rightKeys = new LinkedHashSet<>();
        right.forEach(m -> {
            if (m.get("key") != null) {
                rightKeys.add(m.get("key").toString());
            }
        });
        keys.retainAll(rightKeys);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String key : keys) {
            Map<String, Object> l = left.stream().filter(m -> key.equals(String.valueOf(m.get("key")))).findFirst().orElse(Map.of());
            Map<String, Object> r = right.stream().filter(m -> key.equals(String.valueOf(m.get("key")))).findFirst().orElse(Map.of());
            if (!String.valueOf(l.get("unit")).equals(String.valueOf(r.get("unit")))) {
                continue;
            }
            rows.add(Map.of(
                    "key", key,
                    "label", l.getOrDefault("label", key),
                    "unit", l.getOrDefault("unit", ""),
                    "left", l.get("value"),
                    "right", r.get("value")
            ));
        }
        return rows;
    }
}
