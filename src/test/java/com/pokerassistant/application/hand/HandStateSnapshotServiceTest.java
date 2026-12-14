
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.table.PokerTable;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class HandStateSnapshotServiceTest {

    private final HandLifecycleService lifecycleService =
            new HandLifecycleService();

    private final HandStateSnapshotService snapshotService =
            new HandStateSnapshotService();

    @Test
    void shouldCreateSnapshotForNewHand() {
        PokerTable table = createTable();

        HandLifecycleService.HandSession session =
                startHand(table);

        HandStateSnapshot snapshot =
                snapshotService.snapshot(session);

        assertThat(snapshot.gameId())
                .isEqualTo(session.game().getId());

        assertThat(snapshot.handNumber())
                .isEqualTo(1);

        assertThat(snapshot.stage())
                .isEqualTo(Game.Stage.PRE_FLOP);

        assertThat(snapshot.players())
                .hasSize(2);

        assertThat(snapshot.communityCards())
                .isEmpty();

        assertThat(snapshot.totalContributions())
                .isEqualTo(15);

        assertThat(snapshot.totalPotAmount())
                .isEqualTo(10);

        assertThat(snapshot.totalRefundAmount())
                .isEqualTo(5);

        assertThat(snapshot.refunds())
                .isNotEmpty();
    }

    @Test
    void shouldIncludePlayerStateAndContributions() {
        PokerTable table = createTable();

        HandLifecycleService.HandSession session =
                startHand(table);

        HandStateSnapshot snapshot =
                snapshotService.snapshot(session);

        PlayerHandSnapshot player =
                snapshot.players().get(0);

        assertThat(player.playerId())
                .isNotNull();

        assertThat(player.playerName())
                .isNotBlank();

        assertThat(player.seatNumber())
                .isPositive();

        assertThat(player.status())
                .isIn(
                        PlayerParticipation.Status.ACTIVE,
                        PlayerParticipation.Status.ALL_IN
                );

        assertThat(player.stack())
                .isLessThanOrEqualTo(100);

        assertThat(player.totalContribution())
                .isGreaterThanOrEqualTo(0);
    }

    @Test
    void shouldIncludeCurrentBettingInformation() {
        PokerTable table = createTable();

        HandLifecycleService.HandSession session =
                startHand(table);

        HandStateSnapshot snapshot =
                snapshotService.snapshot(session);

        assertThat(snapshot.bettingStructure())
                .isEqualTo(BettingRound.BettingStructure.NO_LIMIT);

        assertThat(snapshot.currentBet())
                .isEqualTo(10);

        assertThat(snapshot.minimumBet())
                .isEqualTo(10);

        assertThat(snapshot.lastFullRaiseSize())
                .isEqualTo(10);
    }

    @Test
    void shouldKeepSnapshotCollectionsImmutable() {
        PokerTable table = createTable();

        HandLifecycleService.HandSession session =
                startHand(table);

        HandStateSnapshot snapshot =
                snapshotService.snapshot(session);

        assertThatThrownBy(() ->
                snapshot.players().clear()
        ).isInstanceOf(UnsupportedOperationException.class);

        assertThatThrownBy(() ->
                snapshot.communityCards().clear()
        ).isInstanceOf(UnsupportedOperationException.class);

        assertThatThrownBy(() ->
                snapshot.refunds().put(1, 100L)
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldNotModifyOriginalHandWhenCreatingSnapshot() {
        PokerTable table = createTable();

        HandLifecycleService.HandSession session =
                startHand(table);

        Map<Integer, Long> originalContributions =
                session.contributionTracker().getContributions();

        snapshotService.snapshot(session);

        assertThat(session.contributionTracker().getContributions())
                .isEqualTo(originalContributions);

        assertThat(session.game().getStage())
                .isEqualTo(Game.Stage.PRE_FLOP);
    }

    private HandLifecycleService.HandSession startHand(
            PokerTable table
    ) {
        return lifecycleService.startHand(
                1,
                table,
                new BlindStructure(5, 10, 0),
                BettingRound.BettingStructure.NO_LIMIT,
                10
        );
    }

    private PokerTable createTable() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(
                1,
                new Player("Player 1"),
                100
        );

        table.seatPlayer(
                2,
                new Player("Player 2"),
                100
        );

        table.setDealerButton(1);

        return table;
    }
}
