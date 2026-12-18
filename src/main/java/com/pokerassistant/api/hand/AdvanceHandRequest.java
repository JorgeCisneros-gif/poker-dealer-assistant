package com.pokerassistant.api.hand;

import com.pokerassistant.domain.card.Card;

import java.util.List;
import java.util.Objects;

/**
 * Complete community-card board after dealing the next street.
 * The domain progression service validates the expected board size and stage.
 */
public record AdvanceHandRequest(List<Card> communityCards) {

    public AdvanceHandRequest {
        Objects.requireNonNull(communityCards, "Community cards cannot be null");
        communityCards = List.copyOf(communityCards);
        if (communityCards.isEmpty()) {
            throw new IllegalArgumentException("Community cards cannot be empty");
        }
    }
}
