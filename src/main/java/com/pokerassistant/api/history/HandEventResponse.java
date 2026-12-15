
package com.pokerassistant.api.history;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.history.HandEvent;
import com.pokerassistant.domain.history.HandEventType;
import com.pokerassistant.domain.game.Game;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record HandEventResponse(
        UUID eventId,
        long sequence,
        String occurredAt,
        HandEventType type,
        Game.Stage stage,
        Integer seatNumber,
        String action,
        long amount,
        List<Card> cards,
        Map<String, String> details
) {

    public static HandEventResponse from(HandEvent event) {
        return new HandEventResponse(
                event.eventId(),
                event.sequence(),
                event.occurredAt().toString(),
                event.type(),
                event.stage(),
                event.seatNumber(),
                event.action(),
                event.amount(),
                event.cards(),
                event.details()
        );
    }
}
