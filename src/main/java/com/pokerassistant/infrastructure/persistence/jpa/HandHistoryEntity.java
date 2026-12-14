package com.pokerassistant.infrastructure.persistence.jpa;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "hand_history",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_hand_history_game_hand",
                        columnNames = {"game_id", "hand_number"}
                )
        }
)
public class HandHistoryEntity {

    @Id
    private UUID id;

    @Column(name = "game_id", nullable = false)
    private UUID gameId;

    @Column(name = "hand_number", nullable = false)
    private long handNumber;

    @OneToMany(
            mappedBy = "history",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @OrderBy("sequence ASC")
    private List<HandEventEntity> events = new ArrayList<>();

    protected HandHistoryEntity() {
    }

    public HandHistoryEntity(
            UUID id,
            UUID gameId,
            long handNumber
    ) {
        this.id = Objects.requireNonNull(id);
        this.gameId = Objects.requireNonNull(gameId);

        if (handNumber <= 0) {
            throw new IllegalArgumentException(
                    "Hand number must be greater than zero"
            );
        }

        this.handNumber = handNumber;
    }

    public void addEvent(HandEventEntity event) {
        Objects.requireNonNull(event, "Event cannot be null");

        event.setHistory(this);
        events.add(event);
    }

    public UUID getId() {
        return id;
    }

    public UUID getGameId() {
        return gameId;
    }

    public long getHandNumber() {
        return handNumber;
    }

    public List<HandEventEntity> getEvents() {
        return List.copyOf(events);
    }
}