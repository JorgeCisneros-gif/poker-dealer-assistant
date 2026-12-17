
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class HandContributionTracker {

    private final Map<Integer, Long> contributionsBySeat =
            new LinkedHashMap<>();

    public void registerContribution(int seatNumber, long amount) {
        if (seatNumber <= 0) {
            throw new IllegalArgumentException(
                    "Seat number must be greater than zero"
            );
        }

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Contribution must be greater than zero"
            );
        }

        contributionsBySeat.merge(
                seatNumber,
                amount,
                Math::addExact
        );
    }

    public void registerRound(BettingRound round) {
        Objects.requireNonNull(round, "Betting round cannot be null");

        round.getStreetContributions().forEach((seatNumber, amount) -> {
            if (amount > 0) {
                registerContribution(seatNumber, amount);
            }
        });
    }

    public long getContribution(int seatNumber) {
        if (seatNumber <= 0) {
            throw new IllegalArgumentException(
                    "Seat number must be greater than zero"
            );
        }

        return contributionsBySeat.getOrDefault(seatNumber, 0L);
    }

    public long getTotalContributions() {
        return contributionsBySeat.values()
                .stream()
                .mapToLong(Long::longValue)
                .reduce(0L, Math::addExact);
    }

    public Map<Integer, Long> getContributions() {
        return Collections.unmodifiableMap(
                new LinkedHashMap<>(contributionsBySeat)
        );
    }

    public static HandContributionTracker reconstitute(Map<Integer, Long> contributions) {
        Objects.requireNonNull(contributions, "Contributions cannot be null");
        HandContributionTracker tracker = new HandContributionTracker();
        contributions.forEach((seatNumber, amount) -> {
            if (seatNumber == null || seatNumber <= 0 || amount == null || amount < 0) {
                throw new IllegalArgumentException("Invalid persisted contribution");
            }
            if (amount > 0) {
                tracker.contributionsBySeat.put(seatNumber, amount);
            }
        });
        return tracker;
    }

    public void clear() {
        contributionsBySeat.clear();
    }
}
