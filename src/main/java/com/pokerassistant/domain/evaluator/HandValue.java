
package com.pokerassistant.domain.evaluator;

import java.util.List;
import java.util.Objects;

public record HandValue(
        HandCategory category,
        List<Integer> kickers
) implements Comparable<HandValue> {

    public HandValue {
        Objects.requireNonNull(category, "Hand category cannot be null");
        kickers = List.copyOf(
                Objects.requireNonNull(kickers, "Kickers cannot be null")
        );
    }

    @Override
    public int compareTo(HandValue other) {

        int categoryComparison = Integer.compare(
                this.category.getStrength(),
                other.category.getStrength()
        );

        if (categoryComparison != 0) {
            return categoryComparison;
        }

        int size = Math.min(
                this.kickers.size(),
                other.kickers.size()
        );

        for (int i = 0; i < size; i++) {

            int comparison = Integer.compare(
                    this.kickers.get(i),
                    other.kickers.get(i)
            );

            if (comparison != 0) {
                return comparison;
            }
        }

        return Integer.compare(
                this.kickers.size(),
                other.kickers.size()
        );
    }
}
