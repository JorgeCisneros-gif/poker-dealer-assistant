
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StartHandCommand(
        long handNumber,
        int tableCapacity,
        int dealerButtonSeatNumber,
        List<PlayerAtSeat> players,
        long smallBlind,
        long bigBlind,
        long ante,
        BettingRound.BettingStructure bettingStructure,
        long minimumBet
) {

    public StartHandCommand {
        if (handNumber <= 0) {
            throw new IllegalArgumentException(
                    "Hand number must be greater than zero"
            );
        }

        if (tableCapacity < 2) {
            throw new IllegalArgumentException(
                    "Table capacity must be at least two"
            );
        }

        if (dealerButtonSeatNumber <= 0
                || dealerButtonSeatNumber > tableCapacity) {
            throw new IllegalArgumentException(
                    "Invalid dealer button seat number"
            );
        }

        players = List.copyOf(
                Objects.requireNonNull(players, "Players cannot be null")
        );

        if (players.size() < 2) {
            throw new IllegalArgumentException(
                    "At least two players are required"
            );
        }

        if (players.size() > tableCapacity) {
            throw new IllegalArgumentException(
                    "Players exceed table capacity"
            );
        }

        if (ante != 0) {
            throw new UnsupportedOperationException(
                    "Ante is not supported yet"
            );
        }

        Objects.requireNonNull(
                bettingStructure,
                "Betting structure cannot be null"
        );

        if (minimumBet <= 0) {
            throw new IllegalArgumentException(
                    "Minimum bet must be greater than zero"
            );
        }
    }

    public record PlayerAtSeat(
            UUID playerId,
            String playerName,
            int seatNumber,
            long initialStack
    ) {

        public PlayerAtSeat {
            if (playerName == null || playerName.isBlank()) {
                throw new IllegalArgumentException(
                        "Player name cannot be blank"
                );
            }

            playerName = playerName.trim();

            if (seatNumber <= 0) {
                throw new IllegalArgumentException(
                        "Seat number must be greater than zero"
                );
            }

            if (initialStack <= 0) {
                throw new IllegalArgumentException(
                        "Initial stack must be greater than zero"
                );
            }
        }
    }
}
