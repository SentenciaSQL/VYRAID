package com.sentencia.sql.hub.equipment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "equipment")
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "connected_account_id", nullable = false)
    private UUID connectedAccountId;

    @Column(name = "game_id", nullable = false)
    private String gameId;

    @Column(name = "character_id")
    private String characterId;

    @Column(nullable = false)
    private String slot;

    @Column(name = "game_item_id")
    private UUID gameItemId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_payload", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> rawPayload = Map.of();

    public UUID getId() {
        return id;
    }

    public UUID getConnectedAccountId() {
        return connectedAccountId;
    }

    public void setConnectedAccountId(UUID connectedAccountId) {
        this.connectedAccountId = connectedAccountId;
    }

    public String getGameId() {
        return gameId;
    }

    public void setGameId(String gameId) {
        this.gameId = gameId;
    }

    public String getCharacterId() {
        return characterId;
    }

    public void setCharacterId(String characterId) {
        this.characterId = characterId;
    }

    public String getSlot() {
        return slot;
    }

    public void setSlot(String slot) {
        this.slot = slot;
    }

    public UUID getGameItemId() {
        return gameItemId;
    }

    public void setGameItemId(UUID gameItemId) {
        this.gameItemId = gameItemId;
    }

    public Map<String, Object> getRawPayload() {
        return rawPayload;
    }

    public void setRawPayload(Map<String, Object> rawPayload) {
        this.rawPayload = rawPayload;
    }
}
