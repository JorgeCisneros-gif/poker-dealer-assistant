
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.PlayerParticipation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class HandRunoutService {

    private final CommunityCardService communityCardService;
    private final CardValidation cardValidation;

    public HandRunoutService() {
        this(
                new CommunityCardService(),
                new CardValidation()
        );
    }

    public HandRunoutService(
            CommunityCardService communityCardService,
            CardValidation cardValidation
    ) {
        this.communityCardService = Objects.requireNonNull(
                communityCardService,
                "Community card service cannot be null"
        );

        this.cardValidation = Objects.requireNonNull(
                cardValidation,
                "Card validation cannot be null"
        );
    }

    public Game.Stage completeRunout(
            Game game,
            BettingRound bettingRound,
            List<Card> remainingCards
    ) {
        Objects.requireNonNull(game, "Game cannot be null");
        Objects.requireNonNull(
                bettingRound,
                "Betting round cannot be null"
        );
        Objects.requireNonNull(
                remainingCards,
                "Remaining cards cannot be null"
        );

        if (!bettingRound.isComplete()) {
            throw new IllegalStateException(
                    "Betting round must be complete before runout"
            );
        }

        if (game.getStage() == Game.Stage.SHOWDOWN
                || game.getStage() == Game.Stage.COMPLETED) {
            throw new IllegalStateException(
                    "Runout cannot be completed from stage "
                            + game.getStage()
            );
        }

        validatePlayers(game);
        validateNoFurtherBetting(game);
        validateRemainingCards(game, remainingCards);

        List<Card> cards = List.copyOf(remainingCards);

        int index = 0;

        if (game.getStage() == Game.Stage.PRE_FLOP) {
            communityCardService.dealFlop(
                    game,
                    cards.subList(index, index + 3)
            );

            index += 3;
        }

        if (game.getStage() == Game.Stage.FLOP) {
            communityCardService.dealTurn(
                    game,
                    cards.get(index++)
            );
        }

        if (game.getStage() == Game.Stage.TURN) {
            communityCardService.dealRiver(
                    game,
                    cards.get(index)
            );
        }

        if (game.getStage() == Game.Stage.RIVER) {
            game.beginShowdown();
        }

        return game.getStage();
    }

    private void validatePlayers(Game game) {
        long playersRemaining = game.getParticipants()
                .stream()
                .filter(participant -> !participant.hasFolded())
                .count();

        if (playersRemaining < 2) {
            throw new IllegalStateException(
                    "At least two players must remain in the hand"
            );
        }
    }

    private void validateNoFurtherBetting(Game game) {
        long playersAbleToBet = game.getParticipants()
                .stream()
                .filter(PlayerParticipation::isActive)
                .count();

        if (playersAbleToBet > 1) {
            throw new IllegalStateException(
                    "More than one player can still participate in betting"
            );
        }
    }

    private void validateRemainingCards(
            Game game,
            List<Card> remainingCards
    ) {
        int currentCardCount = game.getCommunityCards().size();
        int expectedCards = 5 - currentCardCount;

        if (remainingCards.size() != expectedCards) {
            throw new IllegalArgumentException(
                    "Expected exactly " + expectedCards
                            + " remaining community cards"
            );
        }

        List<Card> allCommunityCards = new ArrayList<>(
                game.getCommunityCards()
        );

        allCommunityCards.addAll(remainingCards);

        cardValidation.validateCommunityCards(allCommunityCards);
    }
}
