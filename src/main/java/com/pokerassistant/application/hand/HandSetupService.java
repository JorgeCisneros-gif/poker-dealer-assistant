
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.table.PokerTable;
import com.pokerassistant.domain.table.Seat;
import com.pokerassistant.domain.table.TablePositionCalculator;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class HandSetupService {

    private final TablePositionCalculator positionCalculator;

    public HandSetupService() {
        this(new TablePositionCalculator());
    }

    public HandSetupService(
            TablePositionCalculator positionCalculator
    ) {
        this.positionCalculator = Objects.requireNonNull(
                positionCalculator,
                "Position calculator cannot be null"
        );
    }

    public record HandSetup(
            Game game,
            BettingRound bettingRound,
            TablePositionCalculator.Positions positions,
            List<PlayerParticipation> participants
    ) {

        public HandSetup {
            Objects.requireNonNull(game);
            Objects.requireNonNull(bettingRound);
            Objects.requireNonNull(positions);
            participants = List.copyOf(participants);
        }
    }

    public HandSetup prepareHand(
            long handNumber,
            PokerTable table,
            BlindStructure blindStructure,
            BettingRound.BettingStructure bettingStructure
    ) {

        Objects.requireNonNull(table, "Table cannot be null");
        Objects.requireNonNull(
                blindStructure,
                "Blind structure cannot be null"
        );
        Objects.requireNonNull(
                bettingStructure,
                "Betting structure cannot be null"
        );

        table.validateReadyToStart();

        if (blindStructure.hasAnte()) {
            throw new UnsupportedOperationException(
                    "Ante is not supported yet"
            );
        }

        TablePositionCalculator.Positions positions =
                positionCalculator.calculate(table);

        List<Seat> occupiedSeats = table.getOccupiedSeats()
                .stream()
                .filter(seat -> seat.getStack() > 0)
                .toList();

        validateBlindStacks(
                table,
                positions,
                blindStructure
        );

        Game game = new Game(handNumber);

        List<PlayerParticipation> participants = occupiedSeats.stream()
                .map(seat -> new PlayerParticipation(
                        seat.getPlayer(),
                        seat.getNumber()
                ))
                .toList();

        participants.forEach(game::addParticipant);

        Map<Integer, Seat> seatsByNumber = new HashMap<>();

        occupiedSeats.forEach(seat ->
                seatsByNumber.put(seat.getNumber(), seat)
        );

        BettingRound bettingRound = new BettingRound(
                participants,
                seatsByNumber,
                bettingStructure,
                blindStructure.getBigBlind(),
                0,
                positions.firstToActPreFlopSeatNumber()
        );

        PlayerParticipation smallBlindPlayer = findParticipant(
                participants,
                positions.smallBlindSeatNumber()
        );

        PlayerParticipation bigBlindPlayer = findParticipant(
                participants,
                positions.bigBlindSeatNumber()
        );

        bettingRound.postBlind(
                smallBlindPlayer,
                Math.min(
                        blindStructure.getSmallBlind(),
                        seatsByNumber.get(
                                positions.smallBlindSeatNumber()
                        ).getStack()
                )
        );

        bettingRound.postBlind(
                bigBlindPlayer,
                Math.min(
                        blindStructure.getBigBlind(),
                        seatsByNumber.get(
                                positions.bigBlindSeatNumber()
                        ).getStack()
                )
        );

        return new HandSetup(
                game,
                bettingRound,
                positions,
                participants
        );
    }

    private void validateBlindStacks(
            PokerTable table,
            TablePositionCalculator.Positions positions,
            BlindStructure blinds
    ) {

        Seat smallBlindSeat = table.getSeat(
                positions.smallBlindSeatNumber()
        );

        Seat bigBlindSeat = table.getSeat(
                positions.bigBlindSeatNumber()
        );

        if (smallBlindSeat.getStack() <= 0
                || bigBlindSeat.getStack() <= 0) {

            throw new IllegalStateException(
                    "Blind players must have chips"
            );
        }
    }

    private PlayerParticipation findParticipant(
            List<PlayerParticipation> participants,
            int seatNumber
    ) {

        return participants.stream()
                .filter(participant ->
                        participant.getSeatNumber() == seatNumber
                )
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Participant not found at seat " + seatNumber
                ));
    }
}
