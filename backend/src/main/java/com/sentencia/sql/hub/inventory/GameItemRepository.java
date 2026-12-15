package com.sentencia.sql.hub.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GameItemRepository extends JpaRepository<GameItem, UUID> {
    List<GameItem> findByConnectedAccountId(UUID connectedAccountId);

    Optional<GameItem> findByIdAndConnectedAccountId(UUID id, UUID connectedAccountId);

    @Modifying
    @Query("delete from GameItem i where i.connectedAccountId = :accountId")
    void deleteByConnectedAccountId(UUID accountId);
}
