
package com.pokerassistant.domain.table;

import com.pokerassistant.domain.player.Player;

import java.util.Objects;

public class Seat {

    private final int number;
    private Player player;
    private long stack;

    public Seat(int number) {
        if (number <= 0) {
            throw new IllegalArgumentException(
                    "Seat number must be greater than zero"
            );
        }

        this.number = number;
        this.stack = 0;
    }

    public int getNumber() {
        return number;
    }

    public Player getPlayer() {
        return player;
    }

    public long getStack() {
        return stack;
    }

    public boolean isOccupied() {
        return player != null;
    }

    public void occupy(Player player, long initialStack) {
        Objects.requireNonNull(player, "Player cannot be null");

        if (isOccupied()) {
            throw new IllegalStateException(
                    "Seat is already occupied"
            );
        }

        validateStack(initialStack);

        this.player = player;
        this.stack = initialStack;
    }

    public void release() {
        if (!isOccupied()) {
            throw new IllegalStateException(
                    "Seat is already empty"
            );
        }

        this.player = null;
        this.stack = 0;
    }

    /**
     * Restores the persisted stack while rebuilding an active hand.
     * This operation is intended for aggregate reconstitution only.
     */
    public void restoreStack(long restoredStack) {
        if (!isOccupied()) {
            throw new IllegalStateException("Cannot restore stack on an empty seat");
        }
        validateStack(restoredStack);
        this.stack = restoredStack;
    }

    public void addChips(long amount) {
        if (!isOccupied()) {
            throw new IllegalStateException(
                    "Cannot add chips to an empty seat"
            );
        }

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Chip amount must be greater than zero"
            );
        }

        this.stack = Math.addExact(this.stack, amount);
    }

    public void removeChips(long amount) {
        if (!isOccupied()) {
            throw new IllegalStateException(
                    "Cannot remove chips from an empty seat"
            );
        }

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Chip amount must be greater than zero"
            );
        }

        if (amount > stack) {
            throw new IllegalArgumentException(
                    "Insufficient chips"
            );
        }

        this.stack -= amount;
    }

    private void validateStack(long stack) {
        if (stack < 0) {
            throw new IllegalArgumentException(
                    "Stack cannot be negative"
            );
        }
    }
}
