
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.player.PlayerParticipation;

import java.util.Objects;
import java.util.UUID;

public record PlayerHandSnapshot(
        UUID playerId,
        String playerName,
        int seatNumber,
        PlayerParticipation.Status status,
        long stack,
        long totalContribution,
        long streetContribution,
        long amountToCall
) {

    public PlayerHandSnapshot {
        Objects.requireNonNull(playerId, "Player ID cannot be null");
        Objects.requireNonNull(playerName, "Player name cannot be null");
        Objects.requireNonNull(status, "Player status cannot be null");

        if (seatNumber <= 0) {
            throw new IllegalArgumentException(
                    "Seat number must be greater than zero"
            );
        }

        if (stack < 0
                || totalContribution < 0
                || streetContribution < 0
                || amountToCall < 0) {
            throw new IllegalArgumentException(
                    "Snapshot amounts cannot be negative"
            );
        }
    }
}
