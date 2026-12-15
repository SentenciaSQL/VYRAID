package com.sentencia.sql.hub.synchronization;

import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountService;
import com.sentencia.sql.hub.infrastructure.http.PageResponse;
import com.sentencia.sql.hub.infrastructure.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sync")
@Tag(name = "Synchronization")
public class SyncController {

    private final SyncService syncService;
    private final SyncHistoryRepository history;
    private final ConnectedAccountService accounts;

    public SyncController(SyncService syncService, SyncHistoryRepository history, ConnectedAccountService accounts) {
        this.syncService = syncService;
        this.history = history;
        this.accounts = accounts;
    }

    @PostMapping("/{accountId}")
    @Operation(summary = "Sincronizar una cuenta conectada de forma manual")
    public SyncHistory run(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID accountId) {
        return syncService.sync(principal.id(), accountId, SyncHistory.Trigger.MANUAL);
    }

    @GetMapping("/{accountId}")
    @Operation(summary = "Historial de sincronizaciones")
    public PageResponse<SyncHistory> list(@AuthenticationPrincipal UserPrincipal principal,
                                          @PathVariable UUID accountId,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        accounts.requireOwned(principal.id(), accountId);
        return PageResponse.from(history.findByConnectedAccountIdOrderByStartedAtDesc(accountId, PageRequest.of(page, Math.min(size, 50))));
    }
}
