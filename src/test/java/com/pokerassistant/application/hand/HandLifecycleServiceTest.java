
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.table.PokerTable;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class HandLifecycleServiceTest {

    private final HandLifecycleService service =
            new HandLifecycleService();

    @Test
    void shouldStartHandWithTwoPlayers() {
        PokerTable table = createTable();

        HandLifecycleService.HandSession session =
                service.startHand(
                        1,
                        table,
                        new BlindStructure(5, 10, 0),
                        BettingRound.BettingStructure.NO_LIMIT,
                        10
                );

        assertThat(session.game().getStage())
                .isEqualTo(Game.Stage.PRE_FLOP);

        assertThat(session.participants())
                .hasSize(2);

        assertThat(session.currentBettingRound())
                .isNotNull();

        assertThat(session.contributionTracker())
                .isNotNull();
    }

    @Test
    void shouldCreateIndependentContributionTrackersForDifferentHands() {
        PokerTable firstTable = createTable();
        PokerTable secondTable = createTable();

        HandLifecycleService.HandSession first =
                service.startHand(
                        1,
                        firstTable,
                        new BlindStructure(5, 10, 0),
                        BettingRound.BettingStructure.NO_LIMIT,
                        10
                );

        HandLifecycleService.HandSession second =
                service.startHand(
                        2,
                        secondTable,
                        new BlindStructure(5, 10, 0),
                        BettingRound.BettingStructure.NO_LIMIT,
                        10
                );

        assertThat(first.contributionTracker())
                .isNotSameAs(second.contributionTracker());
    }

    @Test
    void shouldRejectHandNumberZero() {
        PokerTable table = createTable();

        assertThatThrownBy(() ->
                service.startHand(
                        0,
                        table,
                        new BlindStructure(5, 10, 0),
                        BettingRound.BettingStructure.NO_LIMIT,
                        10
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectAnteUntilSupported() {
        PokerTable table = createTable();

        assertThatThrownBy(() ->
                service.startHand(
                        1,
                        table,
                        new BlindStructure(5, 10, 2),
                        BettingRound.BettingStructure.NO_LIMIT,
                        10
                )
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldRejectTableWithoutDealerButton() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Player 1"), 100);
        table.seatPlayer(2, new Player("Player 2"), 100);

        assertThatThrownBy(() ->
                service.startHand(
                        1,
                        table,
                        new BlindStructure(5, 10, 0),
                        BettingRound.BettingStructure.NO_LIMIT,
                        10
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    private PokerTable createTable() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Player 1"), 100);
        table.seatPlayer(2, new Player("Player 2"), 100);
        table.setDealerButton(1);

        return table;
    }
}
