package com.sentencia.sql.hub.integrations;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class GameAdapterRegistry {

    private final Map<String, GameAdapter> adapters;

    public GameAdapterRegistry(List<GameAdapter> adapters) {
        this.adapters = adapters.stream().collect(Collectors.toMap(GameAdapter::gameId, Function.identity()));
    }

    public Optional<GameAdapter> find(String gameId) {
        return Optional.ofNullable(adapters.get(gameId));
    }

    public GameAdapter require(String gameId) {
        return find(gameId).orElseThrow(() ->
                com.sentencia.sql.hub.infrastructure.error.ApiException.notFound("No hay adaptador para " + gameId));
    }
}
