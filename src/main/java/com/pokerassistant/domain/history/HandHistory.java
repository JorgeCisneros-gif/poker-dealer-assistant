package com.pokerassistant.domain.history;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class HandHistory {

    private final UUID gameId;
    private final long handNumber;
    private final List<HandEvent> events;

    private long lastSequence;

    public HandHistory(UUID gameId, long handNumber) {
        this.gameId = Objects.requireNonNull(
                gameId,
                "Game ID cannot be null"
        );

        if (handNumber <= 0) {
            throw new IllegalArgumentException(
                    "Hand number must be greater than zero"
            );
        }

        this.handNumber = handNumber;
        this.events = new ArrayList<>();
        this.lastSequence = 0;
    }

    public HandEvent append(
            Instant occurredAt,
            HandEventType type,
            Game.Stage stage,
            Integer seatNumber,
            String action,
            long amount,
            List<Card> cards,
            Map<String, String> details
    ) {
        HandEvent event = new HandEvent(
                UUID.randomUUID(),
                gameId,
                handNumber,
                ++lastSequence,
                occurredAt,
                type,
                stage,
                seatNumber,
                action,
                amount,
                cards,
                details
        );

        events.add(event);

        return event;
    }

    public UUID getGameId() {
        return gameId;
    }

    public long getHandNumber() {
        return handNumber;
    }

    public long getLastSequence() {
        return lastSequence;
    }

    public List<HandEvent> getEvents() {
        return List.copyOf(events);
    }

    public boolean isEmpty() {
        return events.isEmpty();
    }
}