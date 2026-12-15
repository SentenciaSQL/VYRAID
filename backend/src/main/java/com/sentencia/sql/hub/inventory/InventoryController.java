package com.sentencia.sql.hub.inventory;

import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountService;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.infrastructure.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
@Tag(name = "Inventory")
public class InventoryController {

    private final ConnectedAccountService accounts;
    private final GameItemRepository items;

    public InventoryController(ConnectedAccountService accounts, GameItemRepository items) {
        this.accounts = accounts;
        this.items = items;
    }

    @GetMapping("/{accountId}")
    @Operation(summary = "Inventario sincronizado")
    public List<GameItem> list(@AuthenticationPrincipal UserPrincipal principal,
                               @PathVariable UUID accountId,
                               @RequestParam(required = false) String q,
                               @RequestParam(required = false) String rarity,
                               @RequestParam(required = false) String category,
                               @RequestParam(required = false) String location) {
        ConnectedAccount account = accounts.requireOwned(principal.id(), accountId);
        return items.findByConnectedAccountId(account.getId()).stream()
                .filter(item -> matches(q, item.getName()))
                .filter(item -> matches(rarity, item.getRarity()))
                .filter(item -> matches(category, item.getCategory()))
                .filter(item -> matches(location, item.getLocation()))
                .toList();
    }

    @GetMapping("/{accountId}/items/{itemId}")
    public GameItem detail(@AuthenticationPrincipal UserPrincipal principal,
                           @PathVariable UUID accountId,
                           @PathVariable UUID itemId) {
        accounts.requireOwned(principal.id(), accountId);
        return items.findByIdAndConnectedAccountId(itemId, accountId)
                .orElseThrow(() -> ApiException.notFound("Objeto no encontrado."));
    }

    private boolean matches(String filter, String value) {
        if (filter == null || filter.isBlank()) {
            return true;
        }
        if (value == null) {
            return false;
        }
        return value.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT));
    }
}
