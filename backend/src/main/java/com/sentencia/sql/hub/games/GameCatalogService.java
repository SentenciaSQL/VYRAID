package com.sentencia.sql.hub.games;

import com.sentencia.sql.hub.games.dto.GameDtos.GameResponse;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.integrations.GameAdapter;
import com.sentencia.sql.hub.integrations.GameAdapterRegistry;
import com.sentencia.sql.hub.integrations.IntegrationReadiness;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GameCatalogService {

    private final GameRepository games;
    private final GameAdapterRegistry adapters;

    public GameCatalogService(GameRepository games, GameAdapterRegistry adapters) {
        this.games = games;
        this.adapters = adapters;
    }

    @Transactional(readOnly = true)
    public List<GameResponse> list() {
        return games.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public GameResponse get(String id) {
        Game game = games.findById(id).orElseThrow(() -> ApiException.notFound("Videojuego no encontrado."));
        return toResponse(game);
    }

    public Game require(String id) {
        return games.findById(id).orElseThrow(() -> ApiException.notFound("Videojuego no encontrado."));
    }

    private GameResponse toResponse(Game game) {
        return adapters.find(game.getId())
                .map(adapter -> {
                    IntegrationReadiness readiness = adapter.readiness();
                    return GameResponse.from(game, readiness.configured(), readiness.status(), readiness.reason());
                })
                .orElseGet(() -> GameResponse.from(game, false, game.getStatus(), game.getStatusReason()));
    }

    public GameAdapter requireAdapter(String gameId) {
        return adapters.find(gameId).orElseThrow(() -> ApiException.notFound("No hay adaptador para " + gameId));
    }
}
