package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.history.HandEventType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "hand_event",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_hand_event_sequence",
                        columnNames = {"history_id", "sequence"}
                )
        }
)
public class HandEventEntity {

    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "history_id", nullable = false)
    private HandHistoryEntity history;

    @Column(nullable = false)
    private long sequence;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private HandEventType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Game.Stage stage;

    @Column(name = "seat_number")
    private Integer seatNumber;

    @Column(length = 50)
    private String action;

    @Column(nullable = false)
    private long amount;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "cards", nullable = false, columnDefinition = "jsonb")
    private List<Card> cards = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details", nullable = false, columnDefinition = "jsonb")
    private Map<String, String> details = Map.of();

    protected HandEventEntity() {
    }

    public HandEventEntity(
            UUID eventId,
            long sequence,
            Instant occurredAt,
            HandEventType type,
            Game.Stage stage,
            Integer seatNumber,
            String action,
            long amount,
            List<Card> cards,
            Map<String, String> details
    ) {
        this.eventId = Objects.requireNonNull(eventId);
        this.occurredAt = Objects.requireNonNull(occurredAt);
        this.type = Objects.requireNonNull(type);
        this.stage = Objects.requireNonNull(stage);

        if (sequence <= 0) {
            throw new IllegalArgumentException(
                    "Event sequence must be greater than zero"
            );
        }

        if (amount < 0) {
            throw new IllegalArgumentException(
                    "Event amount cannot be negative"
            );
        }

        this.sequence = sequence;
        this.seatNumber = seatNumber;
        this.action = action;
        this.amount = amount;
        this.cards = cards == null ? List.of() : List.copyOf(cards);
        this.details = details == null ? Map.of() : Map.copyOf(details);
    }

    void setHistory(HandHistoryEntity history) {
        this.history = Objects.requireNonNull(history);
    }

    public UUID getEventId() {
        return eventId;
    }

    public long getSequence() {
        return sequence;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public HandEventType getType() {
        return type;
    }

    public Game.Stage getStage() {
        return stage;
    }

    public Integer getSeatNumber() {
        return seatNumber;
    }

    public String getAction() {
        return action;
    }

    public long getAmount() {
        return amount;
    }

    public List<Card> getCards() {
        return cards;
    }

    public Map<String, String> getDetails() {
        return details;
    }
}