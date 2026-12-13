
package com.pokerassistant.domain.pot;

import java.util.Set;

public class SidePot extends Pot {

    public SidePot(
            int potNumber,
            long amount,
            Set<Integer> contributorSeatNumbers,
            Set<Integer> eligibleSeatNumbers
    ) {
        super(
                potNumber,
                amount,
                contributorSeatNumbers,
                eligibleSeatNumbers
        );

        if (potNumber <= 1) {
            throw new IllegalArgumentException(
                    "A side pot must have a pot number greater than one"
            );
        }
    }
}
