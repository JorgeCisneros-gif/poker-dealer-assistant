
package com.pokerassistant.domain.pot;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PotTest {

    @Test
    void shouldCreateMainPot() {
        Pot pot = new Pot(
                1,
                500,
                Set.of(1, 2, 3),
                Set.of(1, 2)
        );

        assertThat(pot.getPotNumber()).isEqualTo(1);
        assertThat(pot.getAmount()).isEqualTo(500);
        assertThat(pot.isMainPot()).isTrue();
        assertThat(pot.getContributorSeatNumbers())
                .containsExactlyInAnyOrder(1, 2, 3);
        assertThat(pot.getEligibleSeatNumbers())
                .containsExactlyInAnyOrder(1, 2);
    }

    @Test
    void shouldRejectZeroAmount() {
        assertThatThrownBy(() -> new Pot(
                1,
                0,
                Set.of(1, 2),
                Set.of(1, 2)
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectEligiblePlayerWhoDidNotContribute() {
        assertThatThrownBy(() -> new Pot(
                1,
                100,
                Set.of(1, 2),
                Set.of(1, 3)
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectPotWithoutEligiblePlayers() {
        assertThatThrownBy(() -> new Pot(
                1,
                100,
                Set.of(1, 2),
                Set.of()
        )).isInstanceOf(IllegalArgumentException.class);
    }
}
