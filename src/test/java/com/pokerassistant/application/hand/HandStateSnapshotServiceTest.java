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
    private final HandLifecycleService lifecycleService = new HandLifecycleService();
    private final HandStateSnapshotService snapshotService = new HandStateSnapshotService();

    @Test
    void shouldCreateSnapshotForNewHandWithoutRefundingTheBigBlind() {
        PokerTable table = createTable();
        HandLifecycleService.HandSession session = startHand(table);
        HandStateSnapshot snapshot = snapshotService.snapshot(session);

        assertThat(snapshot.gameId()).isEqualTo(session.game().getId());
        assertThat(snapshot.handNumber()).isEqualTo(1);
        assertThat(snapshot.stage()).isEqualTo(Game.Stage.PRE_FLOP);
        assertThat(snapshot.players()).hasSize(2);
        assertThat(snapshot.communityCards()).isEmpty();
        assertThat(snapshot.totalContributions()).isEqualTo(15);
        assertThat(snapshot.totalPotAmount()).isEqualTo(15);
        assertThat(snapshot.totalRefundAmount()).isZero();
        assertThat(snapshot.refunds()).isEmpty();

        assertThat(snapshot.pots()).hasSize(1);
        assertThat(snapshot.pots().get(0).amount()).isEqualTo(15);
        assertThat(snapshot.pots().get(0).contributorSeatNumbers())
                .containsExactlyInAnyOrder(1, 2);
        assertThat(snapshot.pots().get(0).eligibleSeatNumbers())
                .containsExactlyInAnyOrder(1, 2);
    }

    @Test
    void shouldIncludePlayerStateAndContributions() {
        PokerTable table = createTable();
        HandLifecycleService.HandSession session = startHand(table);
        HandStateSnapshot snapshot = snapshotService.snapshot(session);
        PlayerHandSnapshot player = snapshot.players().get(0);

        assertThat(player.playerId()).isNotNull();
        assertThat(player.playerName()).isNotBlank();
        assertThat(player.seatNumber()).isPositive();
        assertThat(player.status()).isIn(
                PlayerParticipation.Status.ACTIVE,
                PlayerParticipation.Status.ALL_IN
        );
        assertThat(player.stack()).isLessThanOrEqualTo(100);
        assertThat(player.totalContribution()).isGreaterThanOrEqualTo(0);
    }

    @Test
    void shouldIncludeCurrentBettingInformation() {
        PokerTable table = createTable();
        HandLifecycleService.HandSession session = startHand(table);
        HandStateSnapshot snapshot = snapshotService.snapshot(session);

        assertThat(snapshot.bettingStructure()).isEqualTo(BettingRound.BettingStructure.NO_LIMIT);
        assertThat(snapshot.currentBet()).isEqualTo(10);
        assertThat(snapshot.minimumBet()).isEqualTo(10);
        assertThat(snapshot.lastFullRaiseSize()).isEqualTo(10);
    }

    @Test
    void shouldCaptureEveryFieldRequiredToRestoreTheBettingEngine() {
        HandLifecycleService.HandSession session = startHand(createTable());

        HandStateSnapshot snapshot = snapshotService.snapshot(session);

        assertThat(snapshot.isRestorableCheckpoint()).isTrue();
        assertThat(snapshot.initialPot()).isZero();
        assertThat(snapshot.firstToActSeatNumber()).isEqualTo(1);
        assertThat(snapshot.streetContributions())
                .containsExactlyInAnyOrderEntriesOf(Map.of(1, 5L, 2, 10L));
        assertThat(snapshot.betAtLastAction()).isEmpty();
        assertThat(snapshot.raiseRightsSeatNumbers())
                .containsExactlyInAnyOrder(1, 2);
        assertThat(snapshot.actionStarted()).isFalse();
        assertThat(snapshot.smallBlindSeatNumber()).isEqualTo(1);
        assertThat(snapshot.bigBlindSeatNumber()).isEqualTo(2);
        assertThat(snapshot.firstToActPreFlopSeatNumber()).isEqualTo(1);
        assertThat(snapshot.firstToActPostFlopSeatNumber()).isEqualTo(2);
    }

    @Test
    void shouldNormalizeMissingFieldsFromLegacyVersionOneSnapshot() {
        HandStateSnapshot current = snapshotService.snapshot(startHand(createTable()));

        HandStateSnapshot legacy = new HandStateSnapshot(
                current.gameId(), current.handNumber(), current.stage(),
                current.dealerButtonSeatNumber(), current.communityCards(),
                current.players(), current.pots(), current.refunds(),
                current.totalContributions(), current.totalPotAmount(),
                current.totalRefundAmount(), current.bettingStructure(),
                current.currentBet(), current.minimumBet(), current.lastFullRaiseSize(),
                current.pendingSeatNumbers(), null, null, current.streetContributions(),
                null, null, null, null, null, null, null
        );

        assertThat(legacy.initialPot()).isZero();
        assertThat(legacy.firstToActSeatNumber()).isZero();
        assertThat(legacy.actionStarted()).isFalse();
        assertThat(legacy.smallBlindSeatNumber()).isZero();
        assertThat(legacy.bigBlindSeatNumber()).isZero();
        assertThat(legacy.firstToActPreFlopSeatNumber()).isZero();
        assertThat(legacy.firstToActPostFlopSeatNumber()).isZero();
        assertThat(legacy.betAtLastAction()).isEmpty();
        assertThat(legacy.raiseRightsSeatNumbers()).containsExactlyInAnyOrder(1, 2);
        assertThat(legacy.isRestorableCheckpoint()).isTrue();
    }

    @Test
    void shouldKeepSnapshotCollectionsImmutable() {
        PokerTable table = createTable();
        HandLifecycleService.HandSession session = startHand(table);
        HandStateSnapshot snapshot = snapshotService.snapshot(session);

        assertThatThrownBy(() -> snapshot.players().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> snapshot.communityCards().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> snapshot.refunds().put(1, 100L))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldNotModifyOriginalHandWhenCreatingSnapshot() {
        PokerTable table = createTable();
        HandLifecycleService.HandSession session = startHand(table);
        Map<Integer, Long> originalContributions =
                session.contributionTracker().getContributions();

        snapshotService.snapshot(session);

        assertThat(session.contributionTracker().getContributions()).isEqualTo(originalContributions);
        assertThat(session.game().getStage()).isEqualTo(Game.Stage.PRE_FLOP);
    }

    private HandLifecycleService.HandSession startHand(PokerTable table) {
        return lifecycleService.startHand(
                1, table, new BlindStructure(5, 10, 0),
                BettingRound.BettingStructure.NO_LIMIT, 10
        );
    }

    private PokerTable createTable() {
        PokerTable table = new PokerTable(6);
        table.seatPlayer(1, new Player("Player 1"), 100);
        table.seatPlayer(2, new Player("Player 2"), 100);
        table.setDealerButton(1);
        return table;
    }
}
