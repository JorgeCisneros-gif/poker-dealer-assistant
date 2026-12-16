package com.pokerassistant.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "active_hand_state")
public class ActiveHandStateEntity {
    @Id @Column(name = "game_id", nullable = false) private UUID gameId;
    @Column(name = "session_id", nullable = false, unique = true) private UUID sessionId;
    @Column(name = "hand_number", nullable = false) private long handNumber;
    @Column(nullable = false, length = 20) private String stage;
    @Column(name = "schema_version", nullable = false) private int schemaVersion;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "state_json", nullable = false, columnDefinition = "jsonb")
    private JsonNode stateJson;
    @Version @Column(nullable = false) private Long version;
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected ActiveHandStateEntity() {}

    public ActiveHandStateEntity(UUID gameId, UUID sessionId, long handNumber,
            String stage, int schemaVersion, JsonNode stateJson) {
        this.gameId = Objects.requireNonNull(gameId);
        this.sessionId = Objects.requireNonNull(sessionId);
        this.handNumber = handNumber;
        this.stage = Objects.requireNonNull(stage);
        this.schemaVersion = schemaVersion;
        this.stateJson = Objects.requireNonNull(stateJson);
    }
    public void replaceState(long handNumber, String stage, int schemaVersion, JsonNode stateJson) {
        this.handNumber = handNumber;
        this.stage = Objects.requireNonNull(stage);
        this.schemaVersion = schemaVersion;
        this.stateJson = Objects.requireNonNull(stateJson);
    }
    public UUID getGameId() { return gameId; }
    public UUID getSessionId() { return sessionId; }
    public long getHandNumber() { return handNumber; }
    public String getStage() { return stage; }
    public int getSchemaVersion() { return schemaVersion; }
    public JsonNode getStateJson() { return stateJson; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
