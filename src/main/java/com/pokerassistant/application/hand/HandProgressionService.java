
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.PlayerParticipation;

import java.util.List;
import java.util.Objects;

public class HandProgressionService {

    private final CommunityCardService communityCardService;

    public HandProgressionService() {
        this(new CommunityCardService());
    }

    public HandProgressionService(
            CommunityCardService communityCardService
    ) {
        this.communityCardService = Objects.requireNonNull(
                communityCardService,
                "Community card service cannot be null"
        );
    }

    public Game.Stage advance(
            Game game,
            BettingRound bettingRound,
            List<Card> communityCards
    ) {
        Objects.requireNonNull(game, "Game cannot be null");
        Objects.requireNonNull(
                bettingRound,
                "Betting round cannot be null"
        );

        if (!bettingRound.isComplete()) {
            throw new IllegalStateException(
                    "Betting round must be complete before advancing"
            );
        }

        long remainingPlayers = game.getParticipants()
                .stream()
                .filter(participant -> !participant.hasFolded())
                .count();

        if (remainingPlayers == 1) {
            game.completeByFold();
            return game.getStage();
        }

        return switch (game.getStage()) {
            case PRE_FLOP -> {
                communityCardService.dealFlop(
                        game,
                        requireCards(communityCards, 3)
                );

                yield game.getStage();
            }

            case FLOP -> {
                communityCardService.dealTurn(
                        game,
                        requireSingleCard(communityCards)
                );

                yield game.getStage();
            }

            case TURN -> {
                communityCardService.dealRiver(
                        game,
                        requireSingleCard(communityCards)
                );

                yield game.getStage();
            }

            case RIVER -> {
                requireNoCards(communityCards);
                game.beginShowdown();

                yield game.getStage();
            }

            case SHOWDOWN, COMPLETED ->
                    throw new IllegalStateException(
                            "Game cannot advance from stage " + game.getStage()
                    );
        };
    }

    private List<Card> requireCards(
            List<Card> cards,
            int expectedSize
    ) {
        Objects.requireNonNull(
                cards,
                "Community cards cannot be null"
        );

        if (cards.size() != expectedSize) {
            throw new IllegalArgumentException(
                    "Expected exactly " + expectedSize
                            + " community cards"
            );
        }

        return cards;
    }

    private Card requireSingleCard(List<Card> cards) {
        return requireCards(cards, 1).get(0);
    }

    private void requireNoCards(List<Card> cards) {
        Objects.requireNonNull(
                cards,
                "Community cards cannot be null"
        );

        if (!cards.isEmpty()) {
            throw new IllegalArgumentException(
                    "No community cards are required for showdown"
            );
        }
    }
}
