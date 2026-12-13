
package com.pokerassistant.domain.pot;

import java.util.Set;
import java.util.TreeSet;

public class Pot {

    private final int potNumber;
    private final long amount;
    private final Set<Integer> contributorSeatNumbers;
    private final Set<Integer> eligibleSeatNumbers;

    public Pot(
            int potNumber,
            long amount,
            Set<Integer> contributorSeatNumbers,
            Set<Integer> eligibleSeatNumbers
    ) {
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

        if (contributorSeatNumbers == null
                || contributorSeatNumbers.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one contributor is required"
            );
        }

        if (eligibleSeatNumbers == null
                || eligibleSeatNumbers.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one eligible player is required"
            );
        }

        if (!contributorSeatNumbers.containsAll(eligibleSeatNumbers)) {
            throw new IllegalArgumentException(
                    "Eligible players must have contributed to the pot"
            );
        }

        if (contributorSeatNumbers.stream().anyMatch(seat -> seat <= 0)
                || eligibleSeatNumbers.stream().anyMatch(seat -> seat <= 0)) {
            throw new IllegalArgumentException(
                    "Seat numbers must be greater than zero"
            );
        }

        this.potNumber = potNumber;
        this.amount = amount;
        this.contributorSeatNumbers = Set.copyOf(
                new TreeSet<>(contributorSeatNumbers)
        );
        this.eligibleSeatNumbers = Set.copyOf(
                new TreeSet<>(eligibleSeatNumbers)
        );
    }

    public int getPotNumber() {
        return potNumber;
    }

    public long getAmount() {
        return amount;
    }

    public Set<Integer> getContributorSeatNumbers() {
        return contributorSeatNumbers;
    }

    public Set<Integer> getEligibleSeatNumbers() {
        return eligibleSeatNumbers;
    }

    public boolean isMainPot() {
        return potNumber == 1;
    }
}
