
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;

import java.util.List;
import java.util.Objects;

public class GameStateMachine {

    private final HandProgressionService progressionService;

    public GameStateMachine() {
        this(new HandProgressionService());
    }

    public GameStateMachine(
            HandProgressionService progressionService
    ) {
        this.progressionService = Objects.requireNonNull(
                progressionService,
                "Progression service cannot be null"
        );
    }

    public Game.Stage advance(
            Game game,
            BettingRound bettingRound,
            List<Card> communityCards
    ) {
        Objects.requireNonNull(game, "Game cannot be null");

        return progressionService.advance(
                game,
                bettingRound,
                communityCards
        );
    }

    public void completeShowdown(Game game) {
        Objects.requireNonNull(game, "Game cannot be null");

        if (game.getStage() != Game.Stage.SHOWDOWN) {
            throw new IllegalStateException(
                    "Game must be at SHOWDOWN to be completed"
            );
        }

        game.completeShowdown();
    }

    public void completeByFold(Game game) {
        Objects.requireNonNull(game, "Game cannot be null");

        game.completeByFold();
    }

    public boolean isCompleted(Game game) {
        Objects.requireNonNull(game, "Game cannot be null");

        return game.getStage() == Game.Stage.COMPLETED;
    }

    public Game.Stage getCurrentStage(Game game) {
        Objects.requireNonNull(game, "Game cannot be null");

        return game.getStage();
    }
}
