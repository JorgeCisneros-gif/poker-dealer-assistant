
package com.pokerassistant.domain.table;

import com.pokerassistant.domain.player.Player;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TablePositionCalculatorTest {

    private final TablePositionCalculator calculator =
            new TablePositionCalculator();

    @Test
    void shouldCalculateHeadsUpPositions() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(2, new Player("Carlos"), 1000);
        table.seatPlayer(5, new Player("Jorge"), 1000);
        table.setDealerButton(5);

        TablePositionCalculator.Positions positions =
                calculator.calculate(table);

        assertThat(positions.dealerButtonSeatNumber()).isEqualTo(5);
        assertThat(positions.smallBlindSeatNumber()).isEqualTo(5);
        assertThat(positions.bigBlindSeatNumber()).isEqualTo(2);
        assertThat(positions.firstToActPreFlopSeatNumber()).isEqualTo(5);
        assertThat(positions.firstToActPostFlopSeatNumber()).isEqualTo(2);
    }

    @Test
    void shouldCalculatePositionsForThreePlayers() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(3, new Player("Carlos"), 1000);
        table.seatPlayer(5, new Player("Pedro"), 1000);
        table.setDealerButton(1);

        TablePositionCalculator.Positions positions =
                calculator.calculate(table);

        assertThat(positions.dealerButtonSeatNumber()).isEqualTo(1);
        assertThat(positions.smallBlindSeatNumber()).isEqualTo(3);
        assertThat(positions.bigBlindSeatNumber()).isEqualTo(5);
        assertThat(positions.firstToActPreFlopSeatNumber()).isEqualTo(1);
        assertThat(positions.firstToActPostFlopSeatNumber()).isEqualTo(3);
    }

    @Test
    void shouldWrapAroundWhenFindingNextOccupiedSeat() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(2, new Player("Jorge"), 1000);
        table.seatPlayer(4, new Player("Carlos"), 1000);
        table.seatPlayer(6, new Player("Pedro"), 1000);
        table.setDealerButton(6);

        TablePositionCalculator.Positions positions =
                calculator.calculate(table);

        assertThat(positions.smallBlindSeatNumber()).isEqualTo(2);
        assertThat(positions.bigBlindSeatNumber()).isEqualTo(4);
        assertThat(positions.firstToActPreFlopSeatNumber()).isEqualTo(6);
    }

    @Test
    void shouldIgnoreEmptySeatsWhenCalculatingPositions() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(4, new Player("Carlos"), 1000);
        table.seatPlayer(6, new Player("Pedro"), 1000);
        table.setDealerButton(4);

        TablePositionCalculator.Positions positions =
                calculator.calculate(table);

        assertThat(positions.smallBlindSeatNumber()).isEqualTo(6);
        assertThat(positions.bigBlindSeatNumber()).isEqualTo(1);
        assertThat(positions.firstToActPreFlopSeatNumber()).isEqualTo(4);
    }

    @Test
    void shouldIgnorePlayersWithoutChipsWhenCalculatingPositions() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(2, new Player("Carlos"), 0);
        table.seatPlayer(4, new Player("Pedro"), 1000);
        table.seatPlayer(6, new Player("Luis"), 1000);
        table.setDealerButton(1);

        TablePositionCalculator.Positions positions =
                calculator.calculate(table);

        assertThat(positions.smallBlindSeatNumber()).isEqualTo(4);
        assertThat(positions.bigBlindSeatNumber()).isEqualTo(6);
        assertThat(positions.firstToActPreFlopSeatNumber()).isEqualTo(1);
    }

    @Test
    void shouldRejectNullTable() {
        assertThatThrownBy(() -> calculator.calculate(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectTableWithoutDealerButton() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(2, new Player("Carlos"), 1000);

        assertThatThrownBy(() -> calculator.calculate(table))
                .isInstanceOf(IllegalStateException.class);
    }
}
