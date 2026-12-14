
package com.pokerassistant.domain.table;

import com.pokerassistant.domain.player.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class PokerTable {

    private final UUID id;
    private final int capacity;
    private final List<Seat> seats;

    private Integer dealerButtonSeatNumber;

    public PokerTable(int capacity) {
        this(UUID.randomUUID(), capacity);
    }

    public PokerTable(UUID id, int capacity) {
        this.id = Objects.requireNonNull(id, "Table ID cannot be null");

        if (capacity < 2) {
            throw new IllegalArgumentException(
                    "Table capacity must be at least two"
            );
        }

        this.capacity = capacity;
        this.seats = new ArrayList<>();

        for (int number = 1; number <= capacity; number++) {
            seats.add(new Seat(number));
        }
    }

    public UUID getId() {
        return id;
    }

    public int getCapacity() {
        return capacity;
    }

    public List<Seat> getSeats() {
        return List.copyOf(seats);
    }

    public List<Seat> getOccupiedSeats() {
        return seats.stream()
                .filter(Seat::isOccupied)
                .sorted(Comparator.comparingInt(Seat::getNumber))
                .toList();
    }

    public int getOccupiedSeatCount() {
        return (int) seats.stream()
                .filter(Seat::isOccupied)
                .count();
    }

    public int getAvailableSeatCount() {
        return capacity - getOccupiedSeatCount();
    }

    public boolean hasEnoughPlayersToStart() {
        return getOccupiedSeatCount() >= 2;
    }

    public Seat getSeat(int seatNumber) {
        return seats.stream()
                .filter(seat -> seat.getNumber() == seatNumber)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Seat does not exist: " + seatNumber
                ));
    }

    public void seatPlayer(
            int seatNumber,
            Player player,
            long initialStack
    ) {
        Objects.requireNonNull(player, "Player cannot be null");

        boolean alreadySeated = seats.stream()
                .filter(Seat::isOccupied)
                .anyMatch(seat ->
                        seat.getPlayer().getId().equals(player.getId())
                );

        if (alreadySeated) {
            throw new IllegalArgumentException(
                    "Player is already seated at this table"
            );
        }

        getSeat(seatNumber).occupy(player, initialStack);
    }

    public void removePlayer(int seatNumber) {
        Seat seat = getSeat(seatNumber);

        seat.release();

        if (Objects.equals(dealerButtonSeatNumber, seatNumber)) {
            dealerButtonSeatNumber = null;
        }
    }

    public void setDealerButton(int seatNumber) {
        Seat seat = getSeat(seatNumber);

        if (!seat.isOccupied()) {
            throw new IllegalArgumentException(
                    "Dealer button must belong to an occupied seat"
            );
        }

        this.dealerButtonSeatNumber = seatNumber;
    }

    public Integer getDealerButtonSeatNumber() {
        return dealerButtonSeatNumber;
    }

    public void validateReadyToStart() {
        if (!hasEnoughPlayersToStart()) {
            throw new IllegalStateException(
                    "At least two players are required"
            );
        }

        if (dealerButtonSeatNumber == null) {
            throw new IllegalStateException(
                    "Dealer button has not been assigned"
            );
        }

        if (!getSeat(dealerButtonSeatNumber).isOccupied()) {
            throw new IllegalStateException(
                    "Dealer button must belong to an occupied seat"
            );
        }

        long playersWithChips = getOccupiedSeats().stream()
                .filter(seat -> seat.getStack() > 0)
                .count();

        if (playersWithChips < 2) {
            throw new IllegalStateException(
                    "At least two players must have chips"
            );
        }
    }
}
