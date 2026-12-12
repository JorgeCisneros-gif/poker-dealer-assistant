
package com.pokerassistant.domain.player;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlayerParticipationTest {

    @Test
    void shouldCreateActiveParticipation() {
        Player player = new Player("Jorge");

        PlayerParticipation participation =
                new PlayerParticipation(player, 1);

        assertThat(participation.getPlayer()).isEqualTo(player);
        assertThat(participation.getSeatNumber()).isEqualTo(1);
        assertThat(participation.getStatus())
                .isEqualTo(PlayerParticipation.Status.ACTIVE);
        assertThat(participation.isActive()).isTrue();
    }

    @Test
    void shouldRejectNullPlayer() {
        assertThatThrownBy(() ->
                new PlayerParticipation(null, 1)
        ).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectInvalidSeatNumber() {
        Player player = new Player("Jorge");

        assertThatThrownBy(() ->
                new PlayerParticipation(player, 0)
        ).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                new PlayerParticipation(player, -1)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldFoldActivePlayer() {
        PlayerParticipation participation =
                new PlayerParticipation(new Player("Jorge"), 1);

        participation.fold();

        assertThat(participation.getStatus())
                .isEqualTo(PlayerParticipation.Status.FOLDED);
        assertThat(participation.hasFolded()).isTrue();
        assertThat(participation.isActive()).isFalse();
    }

    @Test
    void shouldAllowPlayerToGoAllIn() {
        PlayerParticipation participation =
                new PlayerParticipation(new Player("Jorge"), 1);

        participation.goAllIn();

        assertThat(participation.getStatus())
                .isEqualTo(PlayerParticipation.Status.ALL_IN);
        assertThat(participation.isAllIn()).isTrue();
    }

    @Test
    void shouldRejectFoldingPlayerTwice() {
        PlayerParticipation participation =
                new PlayerParticipation(new Player("Jorge"), 1);

        participation.fold();

        assertThatThrownBy(participation::fold)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectGoingAllInTwice() {
        PlayerParticipation participation =
                new PlayerParticipation(new Player("Jorge"), 1);

        participation.goAllIn();

        assertThatThrownBy(participation::goAllIn)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectFoldingPlayerAlreadyAllIn() {
        PlayerParticipation participation =
                new PlayerParticipation(new Player("Jorge"), 1);

        participation.goAllIn();

        assertThatThrownBy(participation::fold)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectGoingAllInAfterFolding() {
        PlayerParticipation participation =
                new PlayerParticipation(new Player("Jorge"), 1);

        participation.fold();

        assertThatThrownBy(participation::goAllIn)
                .isInstanceOf(IllegalStateException.class);
    }
}
