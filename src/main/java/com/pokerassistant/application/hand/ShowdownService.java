
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.evaluator.HandEvaluator;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.result.HandResult;
import com.pokerassistant.domain.pot.PotManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ShowdownService {

    private final HandEvaluator handEvaluator;
    private final CardValidation cardValidation;

    public ShowdownService() {
        this(
                new HandEvaluator(),
                new CardValidation()
        );
    }

    public ShowdownService(
            HandEvaluator handEvaluator,
            CardValidation cardValidation
    ) {
        this.handEvaluator = Objects.requireNonNull(
                handEvaluator,
                "Hand evaluator cannot be null"
        );

        this.cardValidation = Objects.requireNonNull(
                cardValidation,
                "Card validation cannot be null"
        );
    }

    public HandResult resolve(
            Game game,
            PotManager.PotCalculation potCalculation,
            Map<Integer, List<Card>> revealedHoleCards,
            int buttonSeatNumber
    ) {
        Objects.requireNonNull(game, "Game cannot be null");
        Objects.requireNonNull(
                potCalculation,
                "Pot calculation cannot be null"
        );
        Objects.requireNonNull(
                revealedHoleCards,
                "Revealed hole cards cannot be null"
        );

        if (game.getStage() != Game.Stage.SHOWDOWN) {
            throw new IllegalStateException(
                    "Game must be at SHOWDOWN to resolve the hand"
            );
        }

        List<Card> communityCards = game.getCommunityCards();

        if (communityCards.size() != 5) {
            throw new IllegalStateException(
                    "Showdown requires exactly five community cards"
            );
        }

        validateHoleCards(
                communityCards,
                revealedHoleCards
        );

        return HandResult.resolve(
                potCalculation,
                revealedHoleCards,
                communityCards,
                buttonSeatNumber,
                handEvaluator
        );
    }

    private void validateHoleCards(
            List<Card> communityCards,
            Map<Integer, List<Card>> revealedHoleCards
    ) {
        List<Card> allRegisteredCards = new ArrayList<>(
                communityCards
        );

        for (Map.Entry<Integer, List<Card>> entry
                : revealedHoleCards.entrySet()) {

            Integer seatNumber = entry.getKey();
            List<Card> holeCards = entry.getValue();

            if (seatNumber == null || seatNumber <= 0) {
                throw new IllegalArgumentException(
                        "Invalid participant seat number"
                );
            }

            cardValidation.validateHoleCards(holeCards);

            cardValidation.validateNoDuplicatesAcross(
                    allRegisteredCards,
                    holeCards
            );

            allRegisteredCards.addAll(holeCards);
        }
    }
}
