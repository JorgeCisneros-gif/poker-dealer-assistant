
package com.pokerassistant.domain.pot;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SidePotTest {

    @Test
    void shouldCreateSidePot() {
        SidePot sidePot = new SidePot(
                2,
                300,
                Set.of(2, 3, 4),
                Set.of(2, 3)
        );

        assertThat(sidePot.getPotNumber()).isEqualTo(2);
        assertThat(sidePot.getAmount()).isEqualTo(300);
        assertThat(sidePot.isMainPot()).isFalse();
        assertThat(sidePot.getEligibleSeatNumbers())
                .containsExactlyInAnyOrder(2, 3);
    }

    @Test
    void shouldRejectMainPotNumber() {
        assertThatThrownBy(() -> new SidePot(
                1,
                300,
                Set.of(1, 2),
                Set.of(1, 2)
        )).isInstanceOf(IllegalArgumentException.class);
    }
}
