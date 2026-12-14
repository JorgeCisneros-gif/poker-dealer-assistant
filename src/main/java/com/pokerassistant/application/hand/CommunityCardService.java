
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;

import java.util.List;
import java.util.Objects;

public class CommunityCardService {

    public void dealFlop(
            Game game,
            List<Card> cards
    ) {
        Objects.requireNonNull(game, "Game cannot be null");
        Objects.requireNonNull(cards, "Flop cards cannot be null");

        if (cards.size() != 3) {
            throw new IllegalArgumentException(
                    "Flop must contain exactly three cards"
            );
        }

        game.dealFlop(
                cards.get(0),
                cards.get(1),
                cards.get(2)
        );
    }

    public void dealTurn(
            Game game,
            Card card
    ) {
        Objects.requireNonNull(game, "Game cannot be null");
        Objects.requireNonNull(card, "Turn card cannot be null");

        game.dealTurn(card);
    }

    public void dealRiver(
            Game game,
            Card card
    ) {
        Objects.requireNonNull(game, "Game cannot be null");
        Objects.requireNonNull(card, "River card cannot be null");

        game.dealRiver(card);
    }
}
