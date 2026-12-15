package com.sentencia.sql.hub.comparisons;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PlayerComparisonRepository extends JpaRepository<PlayerComparison, UUID> {
    Page<PlayerComparison> findByRequesterUserIdOrderByCreatedAtDesc(UUID requesterUserId, Pageable pageable);
}
