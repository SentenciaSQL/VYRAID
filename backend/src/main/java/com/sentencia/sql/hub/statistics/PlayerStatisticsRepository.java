package com.sentencia.sql.hub.statistics;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlayerStatisticsRepository extends JpaRepository<PlayerStatistics, UUID> {
    List<PlayerStatistics> findByConnectedAccountIdOrderBySnapshotAtDesc(UUID connectedAccountId);

    List<PlayerStatistics> findByConnectedAccountIdAndModeOrderBySnapshotAtDesc(UUID connectedAccountId, String mode);

    Optional<PlayerStatistics> findFirstByConnectedAccountIdAndModeOrderBySnapshotAtDesc(UUID connectedAccountId, String mode);
}
