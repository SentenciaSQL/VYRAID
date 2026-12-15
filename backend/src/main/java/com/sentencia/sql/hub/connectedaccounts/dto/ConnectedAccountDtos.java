package com.sentencia.sql.hub.connectedaccounts.dto;

import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class ConnectedAccountDtos {

    private ConnectedAccountDtos() {
    }

    public record ConnectedAccountResponse(
            UUID id,
            String gameId,
            String gameName,
            String provider,
            String platform,
            String externalId,
            String displayName,
            String status,
            Instant lastSyncedAt,
            Instant tokenExpiresAt,
            Map<String, Object> publicMetadata
    ) {
        public static ConnectedAccountResponse from(ConnectedAccount account) {
            Map<String, Object> meta = account.getMetadata() == null ? Map.of() : account.getMetadata();
            Map<String, Object> filtered = meta.entrySet().stream()
                    .filter(e -> !e.getKey().toLowerCase().contains("token"))
                    .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            return new ConnectedAccountResponse(
                    account.getId(),
                    account.getGame().getId(),
                    account.getGame().getName(),
                    account.getProvider(),
                    account.getPlatform(),
                    account.getExternalId(),
                    account.getDisplayName(),
                    account.getStatus().name(),
                    account.getLastSyncedAt(),
                    account.getTokenExpiresAt(),
                    filtered
            );
        }
    }

    public record LinkStartResponse(String authorizationUrl, String provider, String status) {
    }

    public record SteamLinkRequest(String vanityOrSteamId) {
    }
}
