package com.sentencia.sql.hub.statistics;

import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountService;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/statistics")
@Tag(name = "Statistics")
public class StatisticsController {

    private final ConnectedAccountService accounts;
    private final PlayerStatisticsRepository statistics;

    public StatisticsController(ConnectedAccountService accounts, PlayerStatisticsRepository statistics) {
        this.accounts = accounts;
        this.statistics = statistics;
    }

    @GetMapping("/{accountId}")
    @Operation(summary = "Estadísticas almacenadas (no consulta APIs externas)")
    public List<PlayerStatistics> list(@AuthenticationPrincipal UserPrincipal principal,
                                       @PathVariable UUID accountId,
                                       @RequestParam(required = false) String mode) {
        ConnectedAccount account = accounts.requireOwned(principal.id(), accountId);
        if (mode == null || mode.isBlank()) {
            return statistics.findByConnectedAccountIdOrderBySnapshotAtDesc(account.getId());
        }
        return statistics.findByConnectedAccountIdAndModeOrderBySnapshotAtDesc(account.getId(), mode);
    }
}
