package com.pokerassistant.domain.card;
import java.util.Objects;

public record  Card(Rank rank, Suit suit) {
    public Card {
        Objects.requireNonNull(rank, "Card rank cannot be null");
        Objects.requireNonNull(suit, "Card suit cannot be null");
    }
}
