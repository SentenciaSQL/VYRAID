package com.sentencia.sql.hub.games.dto;

import com.sentencia.sql.hub.games.Game;

import java.util.List;

public final class GameDtos {

    private GameDtos() {
    }

    public record GameResponse(
            String id,
            String name,
            String slug,
            String publisher,
            String provider,
            String status,
            String statusReason,
            boolean configured,
            String documentationUrl,
            List<String> capabilities,
            List<String> platforms,
            String iconKey
    ) {
        public static GameResponse from(Game game, boolean configured, Game.Status runtimeStatus, String reason) {
            return new GameResponse(
                    game.getId(),
                    game.getName(),
                    game.getSlug(),
                    game.getPublisher(),
                    game.getProvider(),
                    runtimeStatus.name(),
                    reason,
                    configured,
                    game.getDocumentationUrl(),
                    game.getCapabilities(),
                    game.getPlatforms(),
                    game.getIconKey()
            );
        }
    }
}
