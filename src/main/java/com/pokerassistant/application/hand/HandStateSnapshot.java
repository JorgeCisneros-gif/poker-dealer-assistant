
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record HandStateSnapshot(
        UUID gameId,
        long handNumber,
        Game.Stage stage,
        int dealerButtonSeatNumber,
        List<Card> communityCards,
        List<PlayerHandSnapshot> players,
        List<PotSnapshot> pots,
        Map<Integer, Long> refunds,
        long totalContributions,
        long totalPotAmount,
        long totalRefundAmount,
        BettingRound.BettingStructure bettingStructure,
        long currentBet,
        long minimumBet,
        long lastFullRaiseSize,
        Set<Integer> pendingSeatNumbers
) {

    public HandStateSnapshot {
        Objects.requireNonNull(gameId, "Game ID cannot be null");
        Objects.requireNonNull(stage, "Game stage cannot be null");
        Objects.requireNonNull(
                bettingStructure,
                "Betting structure cannot be null"
        );

        if (handNumber <= 0 || dealerButtonSeatNumber <= 0) {
            throw new IllegalArgumentException(
                    "Invalid hand number or dealer button"
            );
        }

        communityCards = List.copyOf(communityCards);
        players = List.copyOf(players);
        pots = List.copyOf(pots);

        refunds = Collections.unmodifiableMap(
                new LinkedHashMap<>(refunds)
        );

        pendingSeatNumbers = Collections.unmodifiableSet(
                new LinkedHashSet<>(pendingSeatNumbers)
        );

        if (totalContributions < 0
                || totalPotAmount < 0
                || totalRefundAmount < 0
                || currentBet < 0
                || minimumBet < 0
                || lastFullRaiseSize < 0) {
            throw new IllegalArgumentException(
                    "Snapshot amounts cannot be negative"
            );
        }
    }
}
