package com.pokerassistant.domain.game;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.table.PokerTable;
import com.pokerassistant.domain.table.Seat;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate representing a complete poker game across multiple hands.
 * The PokerTable instance is retained so player identities and chip stacks
 * survive from one hand to the next.
 */
public class GameSession {

    public enum Status {
        ACTIVE,
        COMPLETED
    }

    private final UUID id;
    private final PokerTable table;
    private final BlindStructure blindStructure;
    private final BettingRound.BettingStructure bettingStructure;
    private final long minimumBet;

    private long currentHandNumber;
    private UUID currentHandId;
    private Status status;

    public GameSession(
            UUID id,
            PokerTable table,
            BlindStructure blindStructure,
            BettingRound.BettingStructure bettingStructure,
            long minimumBet
    ) {
        this.id = Objects.requireNonNull(id, "Game session ID cannot be null");
        this.table = Objects.requireNonNull(table, "Poker table cannot be null");
        this.blindStructure = Objects.requireNonNull(
                blindStructure, "Blind structure cannot be null");
        this.bettingStructure = Objects.requireNonNull(
                bettingStructure, "Betting structure cannot be null");

        if (minimumBet <= 0) {
            throw new IllegalArgumentException("Minimum bet must be greater than zero");
        }

        this.minimumBet = minimumBet;
        this.currentHandNumber = 0;
        this.status = Status.ACTIVE;
    }

    public UUID getId() {
        return id;
    }

    public PokerTable getTable() {
        return table;
    }

    public BlindStructure getBlindStructure() {
        return blindStructure;
    }

    public BettingRound.BettingStructure getBettingStructure() {
        return bettingStructure;
    }

    public long getMinimumBet() {
        return minimumBet;
    }

    public long getCurrentHandNumber() {
        return currentHandNumber;
    }

    public UUID getCurrentHandId() {
        return currentHandId;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    public long nextHandNumber() {
        requireActive();
        return Math.addExact(currentHandNumber, 1);
    }

    public void registerStartedHand(long handNumber, UUID handId) {
        requireActive();
        Objects.requireNonNull(handId, "Hand ID cannot be null");

        long expected = Math.addExact(currentHandNumber, 1);
        if (handNumber != expected) {
            throw new IllegalArgumentException(
                    "Expected hand number " + expected + " but received " + handNumber);
        }

        this.currentHandNumber = handNumber;
        this.currentHandId = handId;
    }

    /**
     * Moves the dealer button to the next seat that still has chips.
     * Players who have exhausted their stacks are skipped.
     */
    public int advanceDealerButton() {
        requireActive();

        List<Seat> eligibleSeats = table.getOccupiedSeats().stream()
                .filter(seat -> seat.getStack() > 0)
                .toList();

        if (eligibleSeats.size() < 2) {
            throw new IllegalStateException(
                    "At least two players with chips are required to start another hand");
        }

        Integer currentButton = table.getDealerButtonSeatNumber();
        if (currentButton == null) {
            throw new IllegalStateException("Dealer button has not been assigned");
        }

        int nextButton = eligibleSeats.stream()
                .map(Seat::getNumber)
                .filter(number -> number > currentButton)
                .findFirst()
                .orElse(eligibleSeats.get(0).getNumber());

        table.setDealerButton(nextButton);
        return nextButton;
    }

    public void complete() {
        requireActive();
        this.status = Status.COMPLETED;
    }

    private void requireActive() {
        if (status != Status.ACTIVE) {
            throw new IllegalStateException("Game session is already completed");
        }
    }
}
