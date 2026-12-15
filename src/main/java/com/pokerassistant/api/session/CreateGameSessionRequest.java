package com.pokerassistant.api.session;

import com.pokerassistant.application.session.CreateGameSessionCommand;
import com.pokerassistant.domain.betting.BettingRound;

import java.util.List;
import java.util.UUID;

public record CreateGameSessionRequest(
        int tableCapacity,
        int dealerButtonSeatNumber,
        List<PlayerRequest> players,
        long smallBlind,
        long bigBlind,
        long ante,
        BettingRound.BettingStructure bettingStructure,
        long minimumBet
) {
    public CreateGameSessionCommand toCommand() {
        List<CreateGameSessionCommand.PlayerData> playerData = players == null
                ? null
                : players.stream()
                        .map(player -> new CreateGameSessionCommand.PlayerData(
                                player.playerId(),
                                player.playerName(),
                                player.seatNumber(),
                                player.initialStack()
                        ))
                        .toList();

        return new CreateGameSessionCommand(
                tableCapacity,
                dealerButtonSeatNumber,
                playerData,
                smallBlind,
                bigBlind,
                ante,
                bettingStructure,
                minimumBet
        );
    }

    public record PlayerRequest(
            UUID playerId,
            String playerName,
            int seatNumber,
            long initialStack
    ) {
    }
}
