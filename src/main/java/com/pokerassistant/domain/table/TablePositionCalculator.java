
package com.pokerassistant.domain.table;

import java.util.List;
import java.util.Objects;

public class TablePositionCalculator {

    public record Positions(
            int dealerButtonSeatNumber,
            int smallBlindSeatNumber,
            int bigBlindSeatNumber,
            int firstToActPreFlopSeatNumber,
            int firstToActPostFlopSeatNumber
    ) {
    }

    public Positions calculate(PokerTable table) {

        Objects.requireNonNull(table, "Poker table cannot be null");

        table.validateReadyToStart();

        List<Seat> occupiedSeats = table.getOccupiedSeats()
                .stream()
                .filter(seat -> seat.getStack() > 0)
                .toList();

        if (occupiedSeats.size() < 2) {
            throw new IllegalStateException(
                    "At least two players with chips are required"
            );
        }

        int button = table.getDealerButtonSeatNumber();

        int smallBlind;
        int bigBlind;
        int firstToActPreFlop;
        int firstToActPostFlop;

        if (occupiedSeats.size() == 2) {

            // Heads-Up: dealer is also the small blind.
            smallBlind = button;

            bigBlind = nextOccupiedSeat(
                    occupiedSeats,
                    smallBlind
            );

            firstToActPreFlop = smallBlind;
            firstToActPostFlop = bigBlind;

        } else {

            smallBlind = nextOccupiedSeat(
                    occupiedSeats,
                    button
            );

            bigBlind = nextOccupiedSeat(
                    occupiedSeats,
                    smallBlind
            );

            firstToActPreFlop = nextOccupiedSeat(
                    occupiedSeats,
                    bigBlind
            );

            firstToActPostFlop = smallBlind;
        }

        return new Positions(
                button,
                smallBlind,
                bigBlind,
                firstToActPreFlop,
                firstToActPostFlop
        );
    }

    private int nextOccupiedSeat(
            List<Seat> occupiedSeats,
            int currentSeatNumber
    ) {

        return occupiedSeats.stream()
                .map(Seat::getNumber)
                .filter(number -> number > currentSeatNumber)
                .findFirst()
                .orElseGet(() ->
                        occupiedSeats.get(0).getNumber()
                );
    }
}
