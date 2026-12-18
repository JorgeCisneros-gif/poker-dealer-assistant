package com.pokerassistant.api.hand;

/**
 * Request payload shared by CHECK, CALL, BET, RAISE, FOLD and ALL_IN.
 * The amount is only used by BET and RAISE; other actions calculate or
 * determine their chip movement from the current betting state.
 */
public record PlayerActionRequest(int seatNumber, long amount) {

    public PlayerActionRequest {
        if (seatNumber <= 0) {
            throw new IllegalArgumentException("Seat number must be greater than zero");
        }
        if (amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
    }
}
