
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.pot.Pot;
import com.pokerassistant.domain.pot.PotManager;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class HandIntegrityValidator {

    public void validateForShowdown(
            Game game,
            Map<Integer, Long> contributions,
            PotManager.PotCalculation potCalculation
    ) {
        Objects.requireNonNull(game, "Game cannot be null");

        if (game.getStage() != Game.Stage.SHOWDOWN) {
            throw new IllegalStateException(
                    "Game must be in SHOWDOWN stage"
            );
        }

        if (game.getCommunityCards().size() != 5) {
            throw new IllegalStateException(
                    "Exactly five community cards are required"
            );
        }

        long remainingPlayers = game.getParticipants()
                .stream()
                .filter(player -> !player.hasFolded())
                .count();

        if (remainingPlayers < 2) {
            throw new IllegalStateException(
                    "At least two players must remain for showdown"
            );
        }

        validatePotCalculation(
                game,
                contributions,
                potCalculation
        );
    }

    public void validateForFold(
            Game game,
            Map<Integer, Long> contributions,
            PotManager.PotCalculation potCalculation
    ) {
        Objects.requireNonNull(game, "Game cannot be null");

        if (game.getStage() != Game.Stage.COMPLETED) {
            throw new IllegalStateException(
                    "Game must be completed before fold settlement"
            );
        }

        long remainingPlayers = game.getParticipants()
                .stream()
                .filter(player -> !player.hasFolded())
                .count();

        if (remainingPlayers != 1) {
            throw new IllegalStateException(
                    "Exactly one player must remain after a fold"
            );
        }

        validatePotCalculation(
                game,
                contributions,
                potCalculation
        );
    }

    private void validatePotCalculation(
            Game game,
            Map<Integer, Long> contributions,
            PotManager.PotCalculation potCalculation
    ) {
        Objects.requireNonNull(
                contributions,
                "Contributions cannot be null"
        );

        Objects.requireNonNull(
                potCalculation,
                "Pot calculation cannot be null"
        );

        Map<Integer, PlayerParticipation> participantsBySeat =
                new HashMap<>();

        for (PlayerParticipation participant : game.getParticipants()) {
            participantsBySeat.put(
                    participant.getSeatNumber(),
                    participant
            );
        }

        long totalContributions = 0;

        for (Map.Entry<Integer, Long> entry : contributions.entrySet()) {
            Integer seatNumber = entry.getKey();
            Long amount = entry.getValue();

            if (seatNumber == null || !participantsBySeat.containsKey(seatNumber)) {
                throw new IllegalArgumentException(
                        "Contribution belongs to an unknown seat: "
                                + seatNumber
                );
            }

            if (amount == null || amount < 0) {
                throw new IllegalArgumentException(
                        "Contribution cannot be null or negative"
                );
            }

            totalContributions = Math.addExact(
                    totalContributions,
                    amount
            );
        }

        Set<Integer> potNumbers = new HashSet<>();

        for (Pot pot : potCalculation.pots()) {

            if (pot == null) {
                throw new IllegalArgumentException(
                        "Pot cannot be null"
                );
            }

            if (!potNumbers.add(pot.getPotNumber())) {
                throw new IllegalStateException(
                        "Duplicate pot number: " + pot.getPotNumber()
                );
            }

            for (Integer seatNumber : pot.getContributorSeatNumbers()) {
                if (!participantsBySeat.containsKey(seatNumber)) {
                    throw new IllegalStateException(
                            "Pot contains an unknown contributor seat: "
                                    + seatNumber
                    );
                }
            }

            for (Integer seatNumber : pot.getEligibleSeatNumbers()) {
                PlayerParticipation participant =
                        participantsBySeat.get(seatNumber);

                if (participant == null) {
                    throw new IllegalStateException(
                            "Pot contains an unknown eligible seat: "
                                    + seatNumber
                    );
                }

                if (participant.hasFolded()) {
                    throw new IllegalStateException(
                            "A folded player cannot be eligible for a pot: "
                                    + seatNumber
                    );
                }
            }
        }

        long totalRefunds = 0;

        for (Map.Entry<Integer, Long> entry
                : potCalculation.refunds().entrySet()) {

            Integer seatNumber = entry.getKey();
            Long amount = entry.getValue();

            if (seatNumber == null
                    || !participantsBySeat.containsKey(seatNumber)) {
                throw new IllegalStateException(
                        "Refund belongs to an unknown seat: " + seatNumber
                );
            }

            if (amount == null || amount <= 0) {
                throw new IllegalArgumentException(
                        "Refund amount must be greater than zero"
                );
            }

            totalRefunds = Math.addExact(
                    totalRefunds,
                    amount
            );
        }

        long totalPots = potCalculation.pots()
                .stream()
                .mapToLong(Pot::getAmount)
                .reduce(0L, Math::addExact);

        long totalDistributed = Math.addExact(
                totalPots,
                totalRefunds
        );

        if (totalContributions != totalDistributed) {
            throw new IllegalStateException(
                    "Chip conservation violation. Contributions: "
                            + totalContributions
                            + ", pots and refunds: "
                            + totalDistributed
            );
        }
    }
}
