
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.table.PokerTable;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HandSetupServiceTest {

    private final HandSetupService service = new HandSetupService();

    @Test
    void shouldPrepareHandWithThreePlayers() {
        PokerTable table = createThreePlayerTable();

        HandSetupService.HandSetup setup = service.prepareHand(
                1,
                table,
                new BlindStructure(10, 20, 0),
                BettingRound.BettingStructure.NO_LIMIT
        );

        assertThat(setup.game().getHandNumber()).isEqualTo(1);
        assertThat(setup.game().getStage()).isEqualTo(Game.Stage.PRE_FLOP);

        assertThat(setup.participants()).hasSize(3);
        assertThat(setup.positions().dealerButtonSeatNumber()).isEqualTo(1);
        assertThat(setup.positions().smallBlindSeatNumber()).isEqualTo(2);
        assertThat(setup.positions().bigBlindSeatNumber()).isEqualTo(3);
        assertThat(setup.positions().firstToActPreFlopSeatNumber()).isEqualTo(1);

        assertThat(setup.bettingRound().getCurrentBet()).isEqualTo(20);
        assertThat(setup.bettingRound().getTotalPot()).isEqualTo(30);
        assertThat(setup.bettingRound().getCurrentPlayer().getSeatNumber())
                .isEqualTo(1);
    }

    @Test
    void shouldRegisterSmallBlindAndBigBlindContributions() {
        PokerTable table = createThreePlayerTable();

        HandSetupService.HandSetup setup = service.prepareHand(
                1,
                table,
                new BlindStructure(10, 20, 0),
                BettingRound.BettingStructure.NO_LIMIT
        );

        PlayerParticipation smallBlind = findParticipant(setup, 2);
        PlayerParticipation bigBlind = findParticipant(setup, 3);

        assertThat(setup.bettingRound().getContribution(smallBlind))
                .isEqualTo(10);

        assertThat(setup.bettingRound().getContribution(bigBlind))
                .isEqualTo(20);

        assertThat(table.getSeat(2).getStack()).isEqualTo(990);
        assertThat(table.getSeat(3).getStack()).isEqualTo(980);
    }

    @Test
    void shouldSupportShortStackPostingSmallBlindAllIn() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(2, new Player("Carlos"), 5);
        table.seatPlayer(3, new Player("Pedro"), 1000);
        table.setDealerButton(1);

        HandSetupService.HandSetup setup = service.prepareHand(
                1,
                table,
                new BlindStructure(10, 20, 0),
                BettingRound.BettingStructure.NO_LIMIT
        );

        PlayerParticipation smallBlind = findParticipant(setup, 2);

        assertThat(smallBlind.isAllIn()).isTrue();
        assertThat(table.getSeat(2).getStack()).isZero();
        assertThat(setup.bettingRound().getContribution(smallBlind))
                .isEqualTo(5);
        assertThat(setup.bettingRound().getTotalPot()).isEqualTo(25);
    }

    @Test
    void shouldSupportShortStackPostingBigBlindAllIn() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(2, new Player("Carlos"), 1000);
        table.seatPlayer(3, new Player("Pedro"), 10);
        table.setDealerButton(1);

        HandSetupService.HandSetup setup = service.prepareHand(
                1,
                table,
                new BlindStructure(10, 20, 0),
                BettingRound.BettingStructure.NO_LIMIT
        );

        PlayerParticipation bigBlind = findParticipant(setup, 3);

        assertThat(bigBlind.isAllIn()).isTrue();
        assertThat(table.getSeat(3).getStack()).isZero();
        assertThat(setup.bettingRound().getContribution(bigBlind))
                .isEqualTo(10);
        assertThat(setup.bettingRound().getTotalPot()).isEqualTo(20);
    }

    @Test
    void shouldRejectAnteUntilAntePostingIsImplemented() {
        PokerTable table = createThreePlayerTable();

        assertThatThrownBy(() ->
                service.prepareHand(
                        1,
                        table,
                        new BlindStructure(10, 20, 5),
                        BettingRound.BettingStructure.NO_LIMIT
                )
        ).isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("Ante is not supported yet");
    }

    @Test
    void shouldRejectHandNumberBelowOne() {
        PokerTable table = createThreePlayerTable();

        assertThatThrownBy(() ->
                service.prepareHand(
                        0,
                        table,
                        new BlindStructure(10, 20, 0),
                        BettingRound.BettingStructure.NO_LIMIT
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectTableWithoutEnoughPlayers() {
        PokerTable table = new PokerTable(6);
        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.setDealerButton(1);

        assertThatThrownBy(() ->
                service.prepareHand(
                        1,
                        table,
                        new BlindStructure(10, 20, 0),
                        BettingRound.BettingStructure.NO_LIMIT
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectNullTable() {
        assertThatThrownBy(() ->
                service.prepareHand(
                        1,
                        null,
                        new BlindStructure(10, 20, 0),
                        BettingRound.BettingStructure.NO_LIMIT
                )
        ).isInstanceOf(NullPointerException.class);
    }

    private PokerTable createThreePlayerTable() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(2, new Player("Carlos"), 1000);
        table.seatPlayer(3, new Player("Pedro"), 1000);
        table.setDealerButton(1);

        return table;
    }

    private PlayerParticipation findParticipant(
            HandSetupService.HandSetup setup,
            int seatNumber
    ) {
        return setup.participants().stream()
                .filter(participant ->
                        participant.getSeatNumber() == seatNumber
                )
                .findFirst()
                .orElseThrow();
    }
}
