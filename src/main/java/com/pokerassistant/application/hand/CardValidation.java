
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.card.Card;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class CardValidation {

    public void validateHoleCards(List<Card> cards) {
        Objects.requireNonNull(cards, "Hole cards cannot be null");

        if (cards.size() != 2) {
            throw new IllegalArgumentException(
                    "Exactly two hole cards are required"
            );
        }

        validateUniqueCards(cards);
    }

    public void validateCommunityCards(List<Card> cards) {
        Objects.requireNonNull(
                cards,
                "Community cards cannot be null"
        );

        if (cards.size() > 5) {
            throw new IllegalArgumentException(
                    "Community cards cannot exceed five"
            );
        }

        validateUniqueCards(cards);
    }

    public void validateUniqueCards(List<Card> cards) {
        Objects.requireNonNull(cards, "Cards cannot be null");

        Set<Card> uniqueCards = new HashSet<>();

        for (Card card : cards) {
            Objects.requireNonNull(card, "Card cannot be null");

            if (!uniqueCards.add(card)) {
                throw new IllegalArgumentException(
                        "Duplicate card detected: " + card
                );
            }
        }
    }

    public void validateNoDuplicatesAcross(
            List<Card> first,
            List<Card> second
    ) {
        Objects.requireNonNull(first, "First card list cannot be null");
        Objects.requireNonNull(second, "Second card list cannot be null");

        Set<Card> cards = new HashSet<>();

        for (Card card : first) {
            Objects.requireNonNull(card, "Card cannot be null");
            cards.add(card);
        }

        for (Card card : second) {
            Objects.requireNonNull(card, "Card cannot be null");

            if (!cards.add(card)) {
                throw new IllegalArgumentException(
                        "Card already registered: " + card
                );
            }
        }
    }
}
