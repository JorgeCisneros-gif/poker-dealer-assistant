
package com.pokerassistant.domain.table;

import com.pokerassistant.domain.player.Player;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeatTest {

    @Test
    void shouldCreateEmptySeat() {
        Seat seat = new Seat(1);

        assertThat(seat.getNumber()).isEqualTo(1);
        assertThat(seat.getPlayer()).isNull();
        assertThat(seat.getStack()).isZero();
        assertThat(seat.isOccupied()).isFalse();
    }

    @Test
    void shouldRejectInvalidSeatNumber() {
        assertThatThrownBy(() -> new Seat(0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new Seat(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldOccupySeat() {
        Seat seat = new Seat(1);
        Player player = new Player("Jorge");

        seat.occupy(player, 1000);

        assertThat(seat.getPlayer()).isEqualTo(player);
        assertThat(seat.getStack()).isEqualTo(1000);
        assertThat(seat.isOccupied()).isTrue();
    }

    @Test
    void shouldRejectNullPlayer() {
        Seat seat = new Seat(1);

        assertThatThrownBy(() -> seat.occupy(null, 1000))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectNegativeInitialStack() {
        Seat seat = new Seat(1);
        Player player = new Player("Jorge");

        assertThatThrownBy(() -> seat.occupy(player, -100))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(seat.isOccupied()).isFalse();
    }

    @Test
    void shouldAllowZeroInitialStack() {
        Seat seat = new Seat(1);
        Player player = new Player("Jorge");

        seat.occupy(player, 0);

        assertThat(seat.isOccupied()).isTrue();
        assertThat(seat.getStack()).isZero();
    }

    @Test
    void shouldRejectOccupyingAlreadyOccupiedSeat() {
        Seat seat = new Seat(1);

        seat.occupy(new Player("Jorge"), 1000);

        assertThatThrownBy(() ->
                seat.occupy(new Player("Carlos"), 2000)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldReleaseSeat() {
        Seat seat = new Seat(1);

        seat.occupy(new Player("Jorge"), 1000);
        seat.release();

        assertThat(seat.getPlayer()).isNull();
        assertThat(seat.getStack()).isZero();
        assertThat(seat.isOccupied()).isFalse();
    }

    @Test
    void shouldRejectReleasingEmptySeat() {
        Seat seat = new Seat(1);

        assertThatThrownBy(seat::release)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldAddChipsToOccupiedSeat() {
        Seat seat = new Seat(1);

        seat.occupy(new Player("Jorge"), 1000);
        seat.addChips(500);

        assertThat(seat.getStack()).isEqualTo(1500);
    }

    @Test
    void shouldRemoveChipsFromOccupiedSeat() {
        Seat seat = new Seat(1);

        seat.occupy(new Player("Jorge"), 1000);
        seat.removeChips(300);

        assertThat(seat.getStack()).isEqualTo(700);
    }

    @Test
    void shouldAllowRemovingAllChips() {
        Seat seat = new Seat(1);

        seat.occupy(new Player("Jorge"), 1000);
        seat.removeChips(1000);

        assertThat(seat.getStack()).isZero();
        assertThat(seat.isOccupied()).isTrue();
    }

    @Test
    void shouldRejectAddingChipsToEmptySeat() {
        Seat seat = new Seat(1);

        assertThatThrownBy(() -> seat.addChips(100))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectRemovingChipsFromEmptySeat() {
        Seat seat = new Seat(1);

        assertThatThrownBy(() -> seat.removeChips(100))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectZeroOrNegativeChipAmounts() {
        Seat seat = new Seat(1);
        seat.occupy(new Player("Jorge"), 1000);

        assertThatThrownBy(() -> seat.addChips(0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> seat.addChips(-100))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> seat.removeChips(0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> seat.removeChips(-100))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectRemovingMoreChipsThanAvailable() {
        Seat seat = new Seat(1);
        seat.occupy(new Player("Jorge"), 500);

        assertThatThrownBy(() -> seat.removeChips(600))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(seat.getStack()).isEqualTo(500);
    }

    @Test
    void shouldRejectStackOverflow() {
        Seat seat = new Seat(1);
        seat.occupy(new Player("Jorge"), Long.MAX_VALUE);

        assertThatThrownBy(() -> seat.addChips(1))
                .isInstanceOf(ArithmeticException.class);

        assertThat(seat.getStack()).isEqualTo(Long.MAX_VALUE);
    }
}
