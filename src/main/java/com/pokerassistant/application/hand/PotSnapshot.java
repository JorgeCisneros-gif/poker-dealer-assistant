
package com.pokerassistant.application.hand;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public record PotSnapshot(
        int potNumber,
        long amount,
        Set<Integer> contributorSeatNumbers,
        Set<Integer> eligibleSeatNumbers
) {

    public PotSnapshot {
        if (potNumber <= 0) {
            throw new IllegalArgumentException(
                    "Pot number must be greater than zero"
            );
        }

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Pot amount must be greater than zero"
            );
        }

        contributorSeatNumbers = Collections.unmodifiableSet(
                new LinkedHashSet<>(contributorSeatNumbers)
        );

        eligibleSeatNumbers = Collections.unmodifiableSet(
                new LinkedHashSet<>(eligibleSeatNumbers)
        );

        if (contributorSeatNumbers.isEmpty()) {
            throw new IllegalArgumentException(
                    "Pot must have at least one contributor"
            );
        }

        if (!contributorSeatNumbers.containsAll(eligibleSeatNumbers)) {
            throw new IllegalArgumentException(
                    "Eligible players must be pot contributors"
            );
        }
    }
}
