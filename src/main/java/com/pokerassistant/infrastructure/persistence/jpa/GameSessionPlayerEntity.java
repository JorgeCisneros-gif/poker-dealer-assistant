package com.pokerassistant.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "game_session_player", uniqueConstraints = {
        @UniqueConstraint(name = "uk_game_session_player_seat",
                columnNames = {"session_id", "seat_number"}),
        @UniqueConstraint(name = "uk_game_session_player_identity",
                columnNames = {"session_id", "player_id"})
})
public class GameSessionPlayerEntity {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private GameSessionEntity session;

    @Column(name = "player_id", nullable = false)
    private UUID playerId;

    @Column(name = "player_name", nullable = false, length = 120)
    private String playerName;

    @Column(name = "seat_number", nullable = false)
    private int seatNumber;

    @Column(nullable = false)
    private long stack;

    protected GameSessionPlayerEntity() {
    }

    public GameSessionPlayerEntity(UUID playerId, String playerName,
            int seatNumber, long stack) {
        this.id = UUID.randomUUID();
        this.playerId = Objects.requireNonNull(playerId);
        this.playerName = Objects.requireNonNull(playerName);
        this.seatNumber = seatNumber;
        this.stack = stack;
    }

    void setSession(GameSessionEntity session) {
        this.session = Objects.requireNonNull(session);
    }

    void updateFrom(GameSessionPlayerEntity source) {
        this.playerName = source.playerName;
        this.seatNumber = source.seatNumber;
        this.stack = source.stack;
    }

    public UUID getPlayerId() { return playerId; }
    public String getPlayerName() { return playerName; }
    public int getSeatNumber() { return seatNumber; }
    public long getStack() { return stack; }
}
