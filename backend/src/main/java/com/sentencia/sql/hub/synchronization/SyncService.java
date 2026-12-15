package com.sentencia.sql.hub.synchronization;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentencia.sql.hub.challenges.Challenge;
import com.sentencia.sql.hub.challenges.ChallengeRepository;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountRepository;
import com.sentencia.sql.hub.equipment.Equipment;
import com.sentencia.sql.hub.equipment.EquipmentRepository;
import com.sentencia.sql.hub.infrastructure.config.VyraidProperties;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.integrations.GameAdapter;
import com.sentencia.sql.hub.integrations.GameAdapterRegistry;
import com.sentencia.sql.hub.integrations.GameCapability;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedChallenge;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedEquipment;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedItem;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedMatch;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedProfile;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.StatisticSnapshot;
import com.sentencia.sql.hub.inventory.GameItem;
import com.sentencia.sql.hub.inventory.GameItemRepository;
import com.sentencia.sql.hub.matches.Match;
import com.sentencia.sql.hub.matches.MatchRepository;
import com.sentencia.sql.hub.notifications.NotificationService;
import com.sentencia.sql.hub.profiles.PlayerProfile;
import com.sentencia.sql.hub.profiles.PlayerProfileRepository;
import com.sentencia.sql.hub.statistics.PlayerStatistics;
import com.sentencia.sql.hub.statistics.PlayerStatisticsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SyncService {

    private static final Logger log = LoggerFactory.getLogger(SyncService.class);
    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {
    };

    private final ConnectedAccountRepository accounts;
    private final GameAdapterRegistry adapters;
    private final PlayerProfileRepository profiles;
    private final PlayerStatisticsRepository statistics;
    private final GameItemRepository items;
    private final EquipmentRepository equipment;
    private final MatchRepository matches;
    private final ChallengeRepository challenges;
    private final SyncHistoryRepository history;
    private final NotificationService notifications;
    private final ObjectMapper mapper;
    private final StringRedisTemplate redis;
    private final VyraidProperties properties;

    public SyncService(ConnectedAccountRepository accounts,
                       GameAdapterRegistry adapters,
                       PlayerProfileRepository profiles,
                       PlayerStatisticsRepository statistics,
                       GameItemRepository items,
                       EquipmentRepository equipment,
                       MatchRepository matches,
                       ChallengeRepository challenges,
                       SyncHistoryRepository history,
                       NotificationService notifications,
                       ObjectMapper mapper,
                       StringRedisTemplate redis,
                       VyraidProperties properties) {
        this.accounts = accounts;
        this.adapters = adapters;
        this.profiles = profiles;
        this.statistics = statistics;
        this.items = items;
        this.equipment = equipment;
        this.matches = matches;
        this.challenges = challenges;
        this.history = history;
        this.notifications = notifications;
        this.mapper = mapper;
        this.redis = redis;
        this.properties = properties;
    }

    @Transactional
    public SyncHistory sync(UUID userId, UUID accountId, SyncHistory.Trigger trigger) {
        ConnectedAccount account = accounts.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> ApiException.notFound("Cuenta conectada no encontrada."));
        return syncAccount(account, trigger, false);
    }

    @Transactional
    public SyncHistory syncAccount(ConnectedAccount account, SyncHistory.Trigger trigger, boolean scheduled) {
        String lockKey = "vyraid:sync:lock:" + account.getId();
        Boolean locked = redis.opsForValue().setIfAbsent(lockKey, "1", Duration.ofMinutes(2));
        if (Boolean.FALSE.equals(locked)) {
            return skip(account, trigger, "Ya hay una sincronización en curso.");
        }
        if (scheduled && account.getLastSyncedAt() != null
                && account.getLastSyncedAt().isAfter(Instant.now().minusMillis(properties.getSync().getMinIntervalMs()))) {
            redis.delete(lockKey);
            return skip(account, trigger, "Sincronización reciente; se evita una consulta redundante.");
        }
        GameAdapter adapter = adapters.require(account.getGame().getId());
        if (!adapter.readiness().configured()) {
            redis.delete(lockKey);
            return skip(account, trigger, adapter.readiness().reason());
        }
        SyncHistory record = new SyncHistory();
        record.setConnectedAccountId(account.getId());
        record.setTrigger(trigger);
        record.setStatus(SyncHistory.Status.SUCCESS);
        List<String> scopes = new ArrayList<>();
        Map<String, Object> details = new HashMap<>();
        try {
            if (adapter.supports(GameCapability.PROFILE)) {
                persistProfile(account, adapter.fetchProfile(account));
                scopes.add("PROFILE");
            }
            if (adapter.supports(GameCapability.STATISTICS)) {
                persistStats(account, adapter.fetchStatistics(account));
                scopes.add("STATISTICS");
            }
            if (adapter.supports(GameCapability.INVENTORY)) {
                persistInventory(account, adapter.fetchInventory(account));
                scopes.add("INVENTORY");
            }
            if (adapter.supports(GameCapability.EQUIPMENT)) {
                persistEquipment(account, adapter.fetchEquipment(account));
                scopes.add("EQUIPMENT");
            }
            if (adapter.supports(GameCapability.MATCH_HISTORY)) {
                persistMatches(account, adapter.fetchMatches(account, 0, 25));
                scopes.add("MATCH_HISTORY");
            }
            if (adapter.supports(GameCapability.CHALLENGES)) {
                persistChallenges(account, adapter.fetchChallenges(account));
                scopes.add("CHALLENGES");
            }
            account.setLastSyncedAt(Instant.now());
            accounts.save(account);
            cacheLastSync(account);
        } catch (ApiException e) {
            log.warn("Sync failed for {}: {}", account.getId(), e.getMessage());
            record.setStatus(scopes.isEmpty() ? SyncHistory.Status.FAILED : SyncHistory.Status.PARTIAL);
            record.setErrorMessage(e.getMessage());
            details.put("code", e.getCode());
            notifications.push(account.getUser().getId(), "SYNC_ERROR",
                    "Error al sincronizar " + account.getGame().getName(),
                    e.getMessage(), Map.of("accountId", account.getId().toString()));
        } catch (Exception e) {
            log.error("Sync error", e);
            record.setStatus(SyncHistory.Status.FAILED);
            record.setErrorMessage("Error interno de sincronización.");
        } finally {
            record.setScopes(scopes);
            record.setDetails(details);
            record.setFinishedAt(Instant.now());
            history.save(record);
            redis.delete(lockKey);
        }
        return record;
    }

    private SyncHistory skip(ConnectedAccount account, SyncHistory.Trigger trigger, String reason) {
        SyncHistory record = new SyncHistory();
        record.setConnectedAccountId(account.getId());
        record.setTrigger(trigger);
        record.setStatus(SyncHistory.Status.SKIPPED);
        record.setErrorMessage(reason);
        record.setFinishedAt(Instant.now());
        return history.save(record);
    }

    private void persistProfile(ConnectedAccount account, NormalizedProfile profile) {
        PlayerProfile entity = profiles.findByConnectedAccountId(account.getId()).orElseGet(PlayerProfile::new);
        entity.setConnectedAccount(account);
        entity.setGameId(account.getGame().getId());
        entity.setExternalId(profile.externalId());
        entity.setDisplayName(profile.displayName());
        entity.setPlatform(profile.platform());
        entity.setAvatarUrl(profile.avatarUrl());
        entity.setNormalizedPayload(mapper.convertValue(profile, MAP));
        entity.setRawPayload(safeMap(profile.raw()));
        entity.setSyncedAt(Instant.now());
        profiles.save(entity);
        account.setDisplayName(profile.displayName());
        account.setPlatform(profile.platform());
    }

    private void persistStats(ConnectedAccount account, List<StatisticSnapshot> snapshots) {
        Instant now = Instant.now();
        for (StatisticSnapshot snapshot : snapshots) {
            PlayerStatistics entity = new PlayerStatistics();
            entity.setConnectedAccountId(account.getId());
            entity.setGameId(account.getGame().getId());
            entity.setMode(snapshot.mode());
            entity.setSnapshotAt(now);
            entity.setMetrics(snapshot.metrics().stream().map(m -> mapper.convertValue(m.asMap(), MAP)).toList());
            entity.setRawPayload(safeMap(snapshot.raw()));
            statistics.save(entity);
        }
    }

    private void persistInventory(ConnectedAccount account, List<NormalizedItem> incoming) {
        items.deleteByConnectedAccountId(account.getId());
        for (NormalizedItem item : incoming) {
            GameItem entity = new GameItem();
            entity.setConnectedAccountId(account.getId());
            entity.setGameId(account.getGame().getId());
            entity.setExternalItemId(item.externalItemId());
            entity.setInstanceId(item.instanceId());
            entity.setCharacterId(item.characterId());
            entity.setName(item.name());
            entity.setCategory(item.category());
            entity.setRarity(item.rarity());
            entity.setIconUrl(item.iconUrl());
            entity.setQuantity(item.quantity());
            entity.setLocation(item.location());
            entity.setEquipped(item.equipped());
            entity.setDetails(safeMap(item.details()));
            entity.setRawPayload(safeMap(item.raw()));
            items.save(entity);
        }
    }

    private void persistEquipment(ConnectedAccount account, List<NormalizedEquipment> incoming) {
        equipment.deleteByConnectedAccountId(account.getId());
        for (NormalizedEquipment piece : incoming) {
            Equipment entity = new Equipment();
            entity.setConnectedAccountId(account.getId());
            entity.setGameId(account.getGame().getId());
            entity.setCharacterId(piece.characterId());
            entity.setSlot(piece.slot());
            entity.setRawPayload(safeMap(piece.raw()));
            equipment.save(entity);
        }
    }

    private void persistMatches(ConnectedAccount account, List<NormalizedMatch> incoming) {
        for (NormalizedMatch match : incoming) {
            Match entity = matches.findByConnectedAccountIdAndExternalMatchId(account.getId(), match.externalMatchId())
                    .orElseGet(Match::new);
            entity.setConnectedAccountId(account.getId());
            entity.setGameId(account.getGame().getId());
            entity.setExternalMatchId(match.externalMatchId());
            entity.setMode(match.mode());
            entity.setStartedAt(match.startedAt());
            entity.setDurationSeconds(match.durationSeconds());
            entity.setResult(match.result());
            entity.setMetrics(match.metrics().stream().map(m -> mapper.convertValue(m.asMap(), MAP)).toList());
            entity.setRawPayload(safeMap(match.raw()));
            matches.save(entity);
        }
    }

    private void persistChallenges(ConnectedAccount account, List<NormalizedChallenge> incoming) {
        challenges.deleteByConnectedAccountId(account.getId());
        for (NormalizedChallenge challenge : incoming) {
            Challenge entity = new Challenge();
            entity.setConnectedAccountId(account.getId());
            entity.setGameId(account.getGame().getId());
            entity.setExternalId(challenge.externalId());
            entity.setName(challenge.name());
            entity.setDescription(challenge.description());
            entity.setProgress(challenge.progress());
            entity.setObjective(challenge.objective());
            entity.setStatus(challenge.status());
            entity.setRewards(challenge.rewards() == null ? List.of() : challenge.rewards());
            entity.setRawPayload(safeMap(challenge.raw()));
            challenges.save(entity);
        }
    }

    private void cacheLastSync(ConnectedAccount account) {
        redis.opsForValue().set(
                "vyraid:sync:last:" + account.getId(),
                Instant.now().toString(),
                Duration.ofHours(6)
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> safeMap(Object raw) {
        if (raw == null) {
            return Map.of();
        }
        try {
            return mapper.convertValue(raw, MAP);
        } catch (Exception e) {
            return Map.of("note", "raw-not-serializable");
        }
    }
}
