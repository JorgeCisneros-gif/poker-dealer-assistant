
package com.pokerassistant.domain.table;

import com.pokerassistant.domain.player.Player;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PokerTableTest {

    @Test
    void shouldCreateTableWithConfiguredCapacity() {
        PokerTable table = new PokerTable(6);

        assertThat(table.getCapacity()).isEqualTo(6);
        assertThat(table.getSeats()).hasSize(6);
        assertThat(table.getOccupiedSeatCount()).isZero();
        assertThat(table.getAvailableSeatCount()).isEqualTo(6);
    }

    @Test
    void shouldRejectCapacityBelowTwo() {
        assertThatThrownBy(() -> new PokerTable(1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldSeatPlayerAndAssignInitialStack() {
        PokerTable table = new PokerTable(6);
        Player player = new Player("Jorge");

        table.seatPlayer(2, player, 1000);

        assertThat(table.getSeat(2).isOccupied()).isTrue();
        assertThat(table.getSeat(2).getPlayer()).isEqualTo(player);
        assertThat(table.getSeat(2).getStack()).isEqualTo(1000);
        assertThat(table.getOccupiedSeatCount()).isEqualTo(1);
        assertThat(table.getAvailableSeatCount()).isEqualTo(5);
    }

    @Test
    void shouldRejectPlayerAlreadySeatedAtTable() {
        PokerTable table = new PokerTable(6);
        Player player = new Player("Jorge");

        table.seatPlayer(1, player, 1000);

        assertThatThrownBy(() ->
                table.seatPlayer(2, player, 1000)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectSeatingPlayerOnOccupiedSeat() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);

        assertThatThrownBy(() ->
                table.seatPlayer(1, new Player("Carlos"), 1000)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectNonExistingSeat() {
        PokerTable table = new PokerTable(6);

        assertThatThrownBy(() -> table.getSeat(7))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRemovePlayerAndReleaseSeat() {
        PokerTable table = new PokerTable(6);
        Player player = new Player("Jorge");

        table.seatPlayer(1, player, 1000);
        table.removePlayer(1);

        assertThat(table.getSeat(1).isOccupied()).isFalse();
        assertThat(table.getSeat(1).getStack()).isZero();
        assertThat(table.getOccupiedSeatCount()).isZero();
    }

    @Test
    void shouldClearDealerButtonWhenItsPlayerLeaves() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.setDealerButton(1);

        table.removePlayer(1);

        assertThat(table.getDealerButtonSeatNumber()).isNull();
    }

    @Test
    void shouldAssignDealerButtonToOccupiedSeat() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(3, new Player("Jorge"), 1000);
        table.setDealerButton(3);

        assertThat(table.getDealerButtonSeatNumber()).isEqualTo(3);
    }

    @Test
    void shouldRejectDealerButtonOnEmptySeat() {
        PokerTable table = new PokerTable(6);

        assertThatThrownBy(() -> table.setDealerButton(1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectStartingWithLessThanTwoPlayers() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);

        assertThatThrownBy(table::validateReadyToStart)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectStartingWithoutDealerButton() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(2, new Player("Carlos"), 1000);

        assertThatThrownBy(table::validateReadyToStart)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectStartingWhenOnlyOnePlayerHasChips() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(2, new Player("Carlos"), 0);
        table.setDealerButton(1);

        assertThatThrownBy(table::validateReadyToStart)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldBeReadyWhenTwoPlayersHaveChipsAndButtonIsAssigned() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(2, new Player("Carlos"), 1000);
        table.setDealerButton(1);

        table.validateReadyToStart();

        assertThat(table.hasEnoughPlayersToStart()).isTrue();
    }
}
