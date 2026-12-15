package com.sentencia.sql.hub.synchronization;

import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.connectedaccounts.ConnectedAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(SyncScheduler.class);

    private final ConnectedAccountRepository accounts;
    private final SyncService syncService;

    public SyncScheduler(ConnectedAccountRepository accounts, SyncService syncService) {
        this.accounts = accounts;
        this.syncService = syncService;
    }

    @Scheduled(fixedDelayString = "${vyraid.sync.scheduled-interval-ms:1800000}")
    public void scheduledSync() {
        for (ConnectedAccount account : accounts.findAllLinked()) {
            try {
                syncService.syncAccount(account, SyncHistory.Trigger.SCHEDULED, true);
            } catch (Exception e) {
                log.warn("Scheduled sync skipped for {}: {}", account.getId(), e.getMessage());
            }
        }
    }
}
