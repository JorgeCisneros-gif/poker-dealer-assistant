package com.pokerassistant.api.hand;

import com.pokerassistant.domain.card.Card;

import java.util.List;
import java.util.Objects;

/**
 * Cards to deal in the next transition:
 * three cards for FLOP, one for TURN or RIVER, and an empty list when
 * transitioning from RIVER to SHOWDOWN.
 */
public record AdvanceHandRequest(List<Card> communityCards) {

    public AdvanceHandRequest {
        Objects.requireNonNull(communityCards, "Community cards cannot be null");
        communityCards = List.copyOf(communityCards);
    }
}
