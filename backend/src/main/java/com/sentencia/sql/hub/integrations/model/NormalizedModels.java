package com.sentencia.sql.hub.integrations.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class NormalizedModels {

    private NormalizedModels() {
    }

    public record Metric(String key, String label, Object value, String unit) {
        public Map<String, Object> asMap() {
            return Map.of(
                    "key", key,
                    "label", label,
                    "value", value == null ? 0 : value,
                    "unit", unit == null ? "" : unit
            );
        }
    }

    public record CharacterView(
            String id,
            String className,
            int light,
            String emblemUrl,
            Map<String, Object> extras
    ) {
    }

    public record NormalizedProfile(
            String externalId,
            String displayName,
            String platform,
            String avatarUrl,
            List<CharacterView> characters,
            Map<String, Object> extras,
            Map<String, Object> raw
    ) {
    }

    public record StatisticSnapshot(
            String mode,
            List<Metric> metrics,
            Map<String, Object> raw
    ) {
    }

    public record NormalizedItem(
            String externalItemId,
            String instanceId,
            String characterId,
            String name,
            String category,
            String rarity,
            String iconUrl,
            int quantity,
            String location,
            boolean equipped,
            Map<String, Object> details,
            Map<String, Object> raw
    ) {
    }

    public record NormalizedEquipment(
            String characterId,
            String slot,
            String itemInstanceId,
            Map<String, Object> raw
    ) {
    }

    public record NormalizedMatch(
            String externalMatchId,
            String mode,
            Instant startedAt,
            Integer durationSeconds,
            String result,
            List<Metric> metrics,
            Map<String, Object> raw
    ) {
    }

    public record NormalizedChallenge(
            String externalId,
            String name,
            String description,
            BigDecimal progress,
            BigDecimal objective,
            String status,
            List<Map<String, Object>> rewards,
            Map<String, Object> raw
    ) {
    }

    public record NormalizedRanking(
            String mode,
            String currentRank,
            Integer rankValue,
            List<Metric> metrics,
            Map<String, Object> raw
    ) {
    }
}
