package com.sentencia.sql.hub.matches;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MatchRepository extends JpaRepository<Match, UUID> {
    Page<Match> findByConnectedAccountIdOrderByStartedAtDesc(UUID connectedAccountId, Pageable pageable);

    Optional<Match> findByConnectedAccountIdAndExternalMatchId(UUID connectedAccountId, String externalMatchId);

    Optional<Match> findByIdAndConnectedAccountId(UUID id, UUID connectedAccountId);
}
