
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.pot.PotManager;
import com.pokerassistant.domain.result.HandResult;

import java.util.List;
import java.util.Objects;

public class FoldSettlementService {

    public HandResult resolve(
            Game game,
            PotManager.PotCalculation potCalculation
    ) {
        Objects.requireNonNull(game, "Game cannot be null");
        Objects.requireNonNull(
                potCalculation,
                "Pot calculation cannot be null"
        );

        if (game.getStage() != Game.Stage.COMPLETED) {
            throw new IllegalStateException(
                    "Game must be completed before fold settlement"
            );
        }

        List<PlayerParticipation> remainingPlayers =
                game.getParticipants()
                        .stream()
                        .filter(player -> !player.hasFolded())
                        .toList();

        if (remainingPlayers.size() != 1) {
            throw new IllegalStateException(
                    "Exactly one player must remain in the hand"
            );
        }

        int winnerSeatNumber =
                remainingPlayers.get(0).getSeatNumber();

        return HandResult.resolveByFold(
                potCalculation,
                winnerSeatNumber
        );
    }
}
