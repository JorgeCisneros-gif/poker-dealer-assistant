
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
    void shouldAllowActivePlayerWhoHasNotContributedYet() {
        Pot pot = new Pot(
                1,
                150,
                Set.of(2, 3),
                Set.of(1, 2, 3)
        );

        assertThat(pot.getAmount()).isEqualTo(150);

        assertThat(pot.getContributorSeatNumbers())
                .containsExactlyInAnyOrder(2, 3);

        assertThat(pot.getEligibleSeatNumbers())
                .containsExactlyInAnyOrder(1, 2, 3);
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

    @Test
    void shouldRejectPotWithoutContributors() {
        assertThatThrownBy(() -> new Pot(
                1,
                100,
                Set.of(),
                Set.of(1, 2)
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectInvalidSeatNumbers() {
        assertThatThrownBy(() -> new Pot(
                1,
                100,
                Set.of(0, 2),
                Set.of(1, 2)
        )).isInstanceOf(IllegalArgumentException.class);
    }
}
