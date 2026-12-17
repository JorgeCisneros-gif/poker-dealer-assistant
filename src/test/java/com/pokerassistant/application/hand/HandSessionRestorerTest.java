package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingAction;
import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.game.GameSession;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.table.PokerTable;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class HandSessionRestorerTest {

    @Test
    void shouldRestoreStacksTurnAndRaiseRightsAfterAFullRaise() {
        PokerTable originalTable = createTable();
        HandLifecycleService lifecycle = new HandLifecycleService();
        HandLifecycleService.HandSession original = lifecycle.startHand(
                1,
                originalTable,
                new BlindStructure(5, 10, 0),
                BettingRound.BettingStructure.NO_LIMIT,
                10
        );

        lifecycle.applyBettingAction(
                original,
                original.participants().get(0),
                BettingAction.RAISE,
                30
        );

        HandStateSnapshot snapshot =
                new HandStateSnapshotService().snapshot(original);

        // Simulate a newly loaded JPA aggregate with the latest persisted stacks.
        PokerTable reloadedTable = new PokerTable(
                originalTable.getId(),
                originalTable.getCapacity()
        );
        reloadedTable.seatPlayer(1,
                new Player(originalTable.getSeat(1).getPlayer().getId(), "Player 1"),
                originalTable.getSeat(1).getStack());
        reloadedTable.seatPlayer(2,
                new Player(originalTable.getSeat(2).getPlayer().getId(), "Player 2"),
                originalTable.getSeat(2).getStack());
        reloadedTable.setDealerButton(1);

        UUID sessionId = UUID.randomUUID();
        GameSession persistedSession = GameSession.reconstitute(
                sessionId,
                reloadedTable,
                new BlindStructure(5, 10, 0),
                BettingRound.BettingStructure.NO_LIMIT,
                10,
                1,
                snapshot.gameId(),
                GameSession.Status.ACTIVE
        );

        HandLifecycleService.HandSession restored =
                new HandSessionRestorer().restore(persistedSession, snapshot);

        assertThat(restored.currentBettingRound().getCurrentBet()).isEqualTo(35);
        assertThat(restored.currentBettingRound().getLastFullRaiseSize()).isEqualTo(25);
        assertThat(restored.currentBettingRound().getCurrentPlayer().getSeatNumber())
                .isEqualTo(2);
        assertThat(restored.currentBettingRound().getRaiseRightsSeatNumbers())
                .containsExactly(2);
        assertThat(restored.currentBettingRound().getBetAtLastAction())
                .containsEntry(1, 35L);
        assertThat(restored.table().getSeat(1).getStack())
                .isEqualTo(original.table().getSeat(1).getStack());
        assertThat(restored.contributionTracker().getContributions())
                .isEqualTo(original.contributionTracker().getContributions());
    }

    private PokerTable createTable() {
        PokerTable table = new PokerTable(6);
        table.seatPlayer(1, new Player("Player 1"), 100);
        table.seatPlayer(2, new Player("Player 2"), 100);
        table.setDealerButton(1);
        return table;
    }
}
