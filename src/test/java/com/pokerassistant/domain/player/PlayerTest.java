
package com.pokerassistant.domain.player;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlayerTest {

    @Test
    void shouldCreatePlayerWithGeneratedId() {
        Player player = new Player("Jorge");

        assertThat(player.getId()).isNotNull();
        assertThat(player.getName()).isEqualTo("Jorge");
    }

    @Test
    void shouldCreatePlayerWithProvidedId() {
        UUID id = UUID.randomUUID();

        Player player = new Player(id, "Carlos");

        assertThat(player.getId()).isEqualTo(id);
        assertThat(player.getName()).isEqualTo("Carlos");
    }

    @Test
    void shouldRejectNullId() {
        assertThatThrownBy(() -> new Player(null, "Jorge"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectNullName() {
        assertThatThrownBy(() -> new Player(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectBlankName() {
        assertThatThrownBy(() -> new Player("   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldTrimPlayerName() {
        Player player = new Player("  Jorge  ");

        assertThat(player.getName()).isEqualTo("Jorge");
    }

    @Test
    void shouldRenamePlayer() {
        Player player = new Player("Jorge");

        player.rename("Carlos");

        assertThat(player.getName()).isEqualTo("Carlos");
    }

    @Test
    void shouldRejectInvalidRename() {
        Player player = new Player("Jorge");

        assertThatThrownBy(() -> player.rename(" "))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(player.getName()).isEqualTo("Jorge");
    }

    @Test
    void shouldConsiderPlayersWithSameIdAsEqual() {
        UUID id = UUID.randomUUID();

        Player first = new Player(id, "Jorge");
        Player second = new Player(id, "Carlos");

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }

    @Test
    void shouldConsiderPlayersWithDifferentIdsAsDifferent() {
        Player first = new Player("Jorge");
        Player second = new Player("Carlos");

        assertThat(first).isNotEqualTo(second);
    }
}
