package com.pokerassistant.api.session;

import com.pokerassistant.domain.game.GameSession;
import com.pokerassistant.domain.table.Seat;

import java.util.List;
import java.util.UUID;

public record GameSessionResponse(
        UUID sessionId,
        UUID tableId,
        String status,
        int tableCapacity,
        int dealerButtonSeatNumber,
        long currentHandNumber,
        long smallBlind,
        long bigBlind,
        long ante,
        String bettingStructure,
        long minimumBet,
        List<PlayerResponse> players
) {
    public GameSessionResponse {
        players = List.copyOf(players);
    }

    public static GameSessionResponse from(GameSession session) {
        List<PlayerResponse> players = session.getTable().getOccupiedSeats()
                .stream()
                .map(PlayerResponse::from)
                .toList();

        return new GameSessionResponse(
                session.getId(),
                session.getTable().getId(),
                session.getStatus().name(),
                session.getTable().getCapacity(),
                session.getTable().getDealerButtonSeatNumber(),
                session.getCurrentHandNumber(),
                session.getBlindStructure().getSmallBlind(),
                session.getBlindStructure().getBigBlind(),
                session.getBlindStructure().getAnte(),
                session.getBettingStructure().name(),
                session.getMinimumBet(),
                players
        );
    }

    public record PlayerResponse(
            UUID playerId,
            String playerName,
            int seatNumber,
            long stack
    ) {
        private static PlayerResponse from(Seat seat) {
            return new PlayerResponse(
                    seat.getPlayer().getId(),
                    seat.getPlayer().getName(),
                    seat.getNumber(),
                    seat.getStack()
            );
        }
    }
}
