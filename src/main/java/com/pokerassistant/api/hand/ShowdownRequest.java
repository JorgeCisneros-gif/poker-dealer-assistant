package com.pokerassistant.api.hand;

import com.pokerassistant.domain.card.Card;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Revealed hole cards keyed by table seat number.
 */
public record ShowdownRequest(Map<Integer, List<Card>> revealedHoleCards) {

    public ShowdownRequest {
        Objects.requireNonNull(revealedHoleCards, "Revealed hole cards cannot be null");

        Map<Integer, List<Card>> copy = new LinkedHashMap<>();
        revealedHoleCards.forEach((seatNumber, cards) -> {
            if (seatNumber == null || seatNumber <= 0) {
                throw new IllegalArgumentException("Seat number must be greater than zero");
            }
            Objects.requireNonNull(cards, "Hole cards cannot be null");
            copy.put(seatNumber, List.copyOf(cards));
        });
        revealedHoleCards = Map.copyOf(copy);
    }
}
