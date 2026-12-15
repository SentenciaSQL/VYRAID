package com.sentencia.sql.hub.equipment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface EquipmentRepository extends JpaRepository<Equipment, UUID> {
    List<Equipment> findByConnectedAccountId(UUID connectedAccountId);

    @Modifying
    @Query("delete from Equipment e where e.connectedAccountId = :accountId")
    void deleteByConnectedAccountId(UUID accountId);
}
