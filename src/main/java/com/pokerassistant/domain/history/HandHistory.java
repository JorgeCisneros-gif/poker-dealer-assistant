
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

    public static HandHistory reconstitute(
            UUID gameId,
            long handNumber,
            List<HandEvent> events
    ) {
        Objects.requireNonNull(events, "Events cannot be null");

        HandHistory history = new HandHistory(gameId, handNumber);

        long expectedSequence = 1;

        for (HandEvent event : events) {
            Objects.requireNonNull(event, "Event cannot be null");

            if (!event.gameId().equals(gameId)) {
                throw new IllegalArgumentException(
                        "Event belongs to a different game"
                );
            }

            if (event.handNumber() != handNumber) {
                throw new IllegalArgumentException(
                        "Event belongs to a different hand"
                );
            }

            if (event.sequence() != expectedSequence) {
                throw new IllegalArgumentException(
                        "Invalid event sequence. Expected: "
                                + expectedSequence
                                + ", received: "
                                + event.sequence()
                );
            }

            history.events.add(event);
            history.lastSequence = event.sequence();
            expectedSequence++;
        }

        return history;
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
        long nextSequence = Math.addExact(lastSequence, 1);

        HandEvent event = new HandEvent(
                UUID.randomUUID(),
                gameId,
                handNumber,
                nextSequence,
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
        lastSequence = nextSequence;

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
