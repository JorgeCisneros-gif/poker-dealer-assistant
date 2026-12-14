
package com.pokerassistant.domain.betting;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BlindStructureTest {

    @Test
    void shouldCreateBlindStructureWithoutAnte() {
        BlindStructure blinds = new BlindStructure(10, 20, 0);

        assertThat(blinds.getSmallBlind()).isEqualTo(10);
        assertThat(blinds.getBigBlind()).isEqualTo(20);
        assertThat(blinds.getAnte()).isZero();
        assertThat(blinds.hasAnte()).isFalse();
    }

    @Test
    void shouldCreateBlindStructureWithAnte() {
        BlindStructure blinds = new BlindStructure(10, 20, 5);

        assertThat(blinds.getSmallBlind()).isEqualTo(10);
        assertThat(blinds.getBigBlind()).isEqualTo(20);
        assertThat(blinds.getAnte()).isEqualTo(5);
        assertThat(blinds.hasAnte()).isTrue();
    }

    @Test
    void shouldAllowSmallBlindEqualToBigBlind() {
        BlindStructure blinds = new BlindStructure(20, 20, 0);

        assertThat(blinds.getSmallBlind()).isEqualTo(20);
        assertThat(blinds.getBigBlind()).isEqualTo(20);
    }

    @Test
    void shouldRejectZeroSmallBlind() {
        assertThatThrownBy(() -> new BlindStructure(0, 20, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNegativeSmallBlind() {
        assertThatThrownBy(() -> new BlindStructure(-10, 20, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectBigBlindBelowSmallBlind() {
        assertThatThrownBy(() -> new BlindStructure(20, 10, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNegativeAnte() {
        assertThatThrownBy(() -> new BlindStructure(10, 20, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
