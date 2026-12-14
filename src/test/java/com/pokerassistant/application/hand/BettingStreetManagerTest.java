
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingAction;
import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.table.PokerTable;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BettingStreetManagerTest {

    private PokerTable table;
    private HandSetupService.HandSetup setup;
    private HandContributionTracker tracker;
    private BettingStreetManager manager;

    @BeforeEach
    void setUp() {
        table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(2, new Player("Carlos"), 1000);
        table.seatPlayer(3, new Player("Pedro"), 1000);

        table.setDealerButton(1);

        setup = new HandSetupService().prepareHand(
                1,
                table,
                new BlindStructure(10, 20, 0),
                BettingRound.BettingStructure.NO_LIMIT
        );

        tracker = new HandContributionTracker();

        manager = new BettingStreetManager(
                setup,
                table,
                BettingRound.BettingStructure.NO_LIMIT,
                20,
                tracker
        );
    }

    @Test
    void shouldRegisterInitialBlindContributions() {
        assertThat(tracker.getContribution(2)).isEqualTo(10);
        assertThat(tracker.getContribution(3)).isEqualTo(20);
        assertThat(manager.getTotalPot()).isEqualTo(30);
    }

    @Test
    void shouldCaptureNewBettingContributions() {
        manager.applyAction(
                findParticipant(1),
                BettingAction.CALL,
                0
        );

        assertThat(tracker.getContribution(1)).isEqualTo(20);
        assertThat(manager.getTotalPot()).isEqualTo(50);
    }

    @Test
    void shouldCaptureContributionsAfterBetAndCalls() {
        manager.applyAction(
                findParticipant(1),
                BettingAction.CALL,
                0
        );

        manager.applyAction(
                findParticipant(2),
                BettingAction.CALL,
                0
        );

        manager.applyAction(
                findParticipant(3),
                BettingAction.CHECK,
                0
        );

        assertThat(manager.isCurrentRoundComplete()).isTrue();
        assertThat(manager.getTotalPot()).isEqualTo(60);
    }

    @Test
    void shouldRejectStartingNextStreetBeforeCurrentRoundCompletes() {
        assertThatThrownBy(manager::startNextStreet)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldStartNextStreetWithPreviousPotAsInitialPot() {
        completeCurrentRound();

        BettingRound nextRound = manager.startNextStreet();

        assertThat(nextRound.getInitialPot()).isEqualTo(60);
        assertThat(nextRound.getTotalPot()).isEqualTo(60);
        assertThat(nextRound.getCurrentBet()).isZero();
    }

    @Test
    void shouldStartPostFlopWithFirstActivePlayerAfterButton() {
        completeCurrentRound();

        BettingRound nextRound = manager.startNextStreet();

        assertThat(nextRound.getCurrentPlayer().getSeatNumber())
                .isEqualTo(2);
    }

    @Test
    void shouldDetectPlayersAvailableForNextBettingRound() {
        assertThat(manager.hasEnoughPlayersToContinueBetting())
                .isTrue();
    }

    @Test
    void shouldRejectNextStreetWhenOnlyOnePlayerCanAct() {

        completeCurrentRound();

        findParticipant(2).goAllIn();
        findParticipant(3).goAllIn();

        assertThat(manager.hasEnoughPlayersToContinueBetting())
                .isFalse();

        assertThatThrownBy(manager::startNextStreet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough players");
    }

    @Test
    void shouldRejectNullTracker() {
        assertThatThrownBy(() ->
                new BettingStreetManager(
                        setup,
                        table,
                        BettingRound.BettingStructure.NO_LIMIT,
                        20,
                        null
                )
        ).isInstanceOf(NullPointerException.class);
    }

    private void completeCurrentRound() {
        manager.applyAction(
                findParticipant(1),
                BettingAction.CALL,
                0
        );

        manager.applyAction(
                findParticipant(2),
                BettingAction.CALL,
                0
        );

        manager.applyAction(
                findParticipant(3),
                BettingAction.CHECK,
                0
        );
    }

    private PlayerParticipation findParticipant(int seatNumber) {
        return setup.participants().stream()
                .filter(participant ->
                        participant.getSeatNumber() == seatNumber
                )
                .findFirst()
                .orElseThrow();
    }
}
