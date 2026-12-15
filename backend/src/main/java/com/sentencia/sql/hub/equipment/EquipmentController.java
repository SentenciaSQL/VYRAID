package com.sentencia.sql.hub.equipment;

import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountService;
import com.sentencia.sql.hub.infrastructure.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/equipment")
@Tag(name = "Equipment")
public class EquipmentController {

    private final ConnectedAccountService accounts;
    private final EquipmentRepository equipment;

    public EquipmentController(ConnectedAccountService accounts, EquipmentRepository equipment) {
        this.accounts = accounts;
        this.equipment = equipment;
    }

    @GetMapping("/{accountId}")
    @Operation(summary = "Equipamiento sincronizado")
    public List<Equipment> list(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID accountId) {
        accounts.requireOwned(principal.id(), accountId);
        return equipment.findByConnectedAccountId(accountId);
    }
}
