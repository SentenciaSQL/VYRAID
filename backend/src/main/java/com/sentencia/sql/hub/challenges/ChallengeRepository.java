package com.sentencia.sql.hub.challenges;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ChallengeRepository extends JpaRepository<Challenge, UUID> {
    List<Challenge> findByConnectedAccountId(UUID connectedAccountId);

    @Modifying
    @Query("delete from Challenge c where c.connectedAccountId = :accountId")
    void deleteByConnectedAccountId(UUID accountId);
}
