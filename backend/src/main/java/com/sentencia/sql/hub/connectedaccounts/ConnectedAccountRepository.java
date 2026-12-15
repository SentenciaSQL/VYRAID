package com.sentencia.sql.hub.connectedaccounts;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConnectedAccountRepository extends JpaRepository<ConnectedAccount, UUID> {

    List<ConnectedAccount> findByUserId(UUID userId);

    List<ConnectedAccount> findByUserIdAndStatus(UUID userId, ConnectedAccount.Status status);

    Optional<ConnectedAccount> findByIdAndUserId(UUID id, UUID userId);

    Optional<ConnectedAccount> findByUserIdAndGameId(UUID userId, String gameId);

    Optional<ConnectedAccount> findByUserIdAndGameIdAndExternalId(UUID userId, String gameId, String externalId);

    @Query("select c from ConnectedAccount c where c.status = com.sentencia.sql.hub.connectedaccounts.ConnectedAccount$Status.LINKED")
    List<ConnectedAccount> findAllLinked();
}
