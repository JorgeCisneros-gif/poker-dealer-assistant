package com.pokerassistant.application.session;

import com.pokerassistant.domain.betting.BettingRound;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record CreateGameSessionCommand(
        int tableCapacity,
        int dealerButtonSeatNumber,
        List<PlayerData> players,
        long smallBlind,
        long bigBlind,
        long ante,
        BettingRound.BettingStructure bettingStructure,
        long minimumBet
) {
    public CreateGameSessionCommand {
        if (tableCapacity < 2) {
            throw new IllegalArgumentException("Table capacity must be at least two");
        }
        if (dealerButtonSeatNumber <= 0 || dealerButtonSeatNumber > tableCapacity) {
            throw new IllegalArgumentException("Invalid dealer button seat number");
        }

        players = List.copyOf(Objects.requireNonNull(players, "Players cannot be null"));
        if (players.size() < 2) {
            throw new IllegalArgumentException("At least two players are required");
        }
        if (players.size() > tableCapacity) {
            throw new IllegalArgumentException("Players exceed table capacity");
        }
        if (ante < 0) {
            throw new IllegalArgumentException("Ante cannot be negative");
        }
        Objects.requireNonNull(bettingStructure, "Betting structure cannot be null");
        if (minimumBet <= 0) {
            throw new IllegalArgumentException("Minimum bet must be greater than zero");
        }
    }

    public record PlayerData(
            UUID playerId,
            String playerName,
            int seatNumber,
            long initialStack
    ) {
        public PlayerData {
            if (playerName == null || playerName.isBlank()) {
                throw new IllegalArgumentException("Player name cannot be blank");
            }
            playerName = playerName.trim();
            if (seatNumber <= 0) {
                throw new IllegalArgumentException("Seat number must be greater than zero");
            }
            if (initialStack <= 0) {
                throw new IllegalArgumentException("Initial stack must be greater than zero");
            }
        }
    }
}
