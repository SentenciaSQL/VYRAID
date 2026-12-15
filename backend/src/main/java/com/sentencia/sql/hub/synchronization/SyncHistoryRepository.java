package com.sentencia.sql.hub.synchronization;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SyncHistoryRepository extends JpaRepository<SyncHistory, UUID> {
    Page<SyncHistory> findByConnectedAccountIdOrderByStartedAtDesc(UUID connectedAccountId, Pageable pageable);

    Optional<SyncHistory> findFirstByConnectedAccountIdOrderByStartedAtDesc(UUID connectedAccountId);
}
