
package com.pokerassistant.domain.player;

import java.util.Objects;

public class PlayerParticipation {

    public enum Status {
        ACTIVE,
        FOLDED,
        ALL_IN
    }

    private final Player player;
    private final int seatNumber;
    private Status status;

    public PlayerParticipation(Player player, int seatNumber) {
        this.player = Objects.requireNonNull(
                player,
                "Player cannot be null"
        );

        if (seatNumber <= 0) {
            throw new IllegalArgumentException(
                    "Seat number must be greater than zero"
            );
        }

        this.seatNumber = seatNumber;
        this.status = Status.ACTIVE;
    }

    public static PlayerParticipation reconstitute(
            Player player, int seatNumber, Status status
    ) {
        PlayerParticipation participation = new PlayerParticipation(player, seatNumber);
        participation.status = Objects.requireNonNull(status, "Player status cannot be null");
        return participation;
    }

    public Player getPlayer() {
        return player;
    }

    public int getSeatNumber() {
        return seatNumber;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    public boolean hasFolded() {
        return status == Status.FOLDED;
    }

    public boolean isAllIn() {
        return status == Status.ALL_IN;
    }

    public void fold() {
        if (status != Status.ACTIVE) {
            throw new IllegalStateException(
                    "Only an active player can fold"
            );
        }

        status = Status.FOLDED;
    }

    public void goAllIn() {
        if (status != Status.ACTIVE) {
            throw new IllegalStateException(
                    "Only an active player can go all-in"
            );
        }

        status = Status.ALL_IN;
    }
}
