package com.pokerassistant.domain.history;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record HandEvent(
        UUID eventId,
        UUID gameId,
        long handNumber,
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

    public HandEvent {
        Objects.requireNonNull(eventId, "Event ID cannot be null");
        Objects.requireNonNull(gameId, "Game ID cannot be null");
        Objects.requireNonNull(occurredAt, "Occurred at cannot be null");
        Objects.requireNonNull(type, "Event type cannot be null");
        Objects.requireNonNull(stage, "Game stage cannot be null");

        if (handNumber <= 0) {
            throw new IllegalArgumentException(
                    "Hand number must be greater than zero"
            );
        }

        if (sequence <= 0) {
            throw new IllegalArgumentException(
                    "Event sequence must be greater than zero"
            );
        }

        if (seatNumber != null && seatNumber <= 0) {
            throw new IllegalArgumentException(
                    "Seat number must be greater than zero"
            );
        }

        if (amount < 0) {
            throw new IllegalArgumentException(
                    "Event amount cannot be negative"
            );
        }

        cards = cards == null ? List.of() : List.copyOf(cards);
        details = details == null ? Map.of() : Map.copyOf(details);
    }
}
