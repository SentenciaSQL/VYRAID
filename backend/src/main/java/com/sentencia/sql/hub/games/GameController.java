package com.sentencia.sql.hub.games;

import com.sentencia.sql.hub.games.dto.GameDtos.GameResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/games")
@Tag(name = "Games")
public class GameController {

    private final GameCatalogService catalog;

    public GameController(GameCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    @Operation(summary = "Catálogo de videojuegos y estado de cada integración")
    public List<GameResponse> list() {
        return catalog.list();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un videojuego del catálogo")
    public GameResponse get(@PathVariable String id) {
        return catalog.get(id);
    }
}
