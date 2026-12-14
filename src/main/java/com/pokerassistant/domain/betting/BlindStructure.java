
package com.pokerassistant.domain.betting;

public class BlindStructure {

    private final long smallBlind;
    private final long bigBlind;
    private final long ante;

    public BlindStructure(
            long smallBlind,
            long bigBlind,
            long ante
    ) {

        if (smallBlind <= 0) {
            throw new IllegalArgumentException(
                    "Small blind must be greater than zero"
            );
        }

        if (bigBlind < smallBlind) {
            throw new IllegalArgumentException(
                    "Big blind must be greater than or equal to small blind"
            );
        }

        if (ante < 0) {
            throw new IllegalArgumentException(
                    "Ante cannot be negative"
            );
        }

        this.smallBlind = smallBlind;
        this.bigBlind = bigBlind;
        this.ante = ante;
    }

    public long getSmallBlind() {
        return smallBlind;
    }

    public long getBigBlind() {
        return bigBlind;
    }

    public long getAnte() {
        return ante;
    }

    public boolean hasAnte() {
        return ante > 0;
    }
}
