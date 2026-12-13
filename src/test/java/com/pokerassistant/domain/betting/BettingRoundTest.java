
package com.pokerassistant.domain.betting;

import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.table.Seat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BettingRoundTest {

    private PlayerParticipation player1;
    private PlayerParticipation player2;
    private PlayerParticipation player3;

    private Seat seat1;
    private Seat seat2;
    private Seat seat3;

    private BettingRound bettingRound;

    @BeforeEach
    void setUp() {
        Player playerOne = new Player("Jorge");
        Player playerTwo = new Player("Carlos");
        Player playerThree = new Player("Pedro");

        player1 = new PlayerParticipation(playerOne, 1);
        player2 = new PlayerParticipation(playerTwo, 2);
        player3 = new PlayerParticipation(playerThree, 3);

        seat1 = new Seat(1);
        seat2 = new Seat(2);
        seat3 = new Seat(3);

        seat1.occupy(playerOne, 1000);
        seat2.occupy(playerTwo, 1000);
        seat3.occupy(playerThree, 1000);

        bettingRound = new BettingRound(
                List.of(player1, player2, player3),
                Map.of(
                        1, seat1,
                        2, seat2,
                        3, seat3
                ),
                BettingRound.BettingStructure.NO_LIMIT,
                100,
                0,
                1
        );
    }

    @Test
    void shouldStartWithConfiguredFirstPlayer() {
        assertThat(bettingRound.getCurrentPlayer())
                .isEqualTo(player1);

        assertThat(bettingRound.isComplete()).isFalse();
    }

    @Test
    void shouldRegisterBetAndUpdateStack() {
        bettingRound.applyAction(
                player1,
                BettingAction.BET,
                100
        );

        assertThat(seat1.getStack()).isEqualTo(900);
        assertThat(bettingRound.getCurrentBet()).isEqualTo(100);
        assertThat(bettingRound.getTotalPot()).isEqualTo(100);

        assertThat(bettingRound.getCurrentPlayer())
                .isEqualTo(player2);

        assertThat(bettingRound.getAmountToCall(player2))
                .isEqualTo(100);
    }

    @Test
    void shouldRegisterCallAndUpdateStack() {
        bettingRound.applyAction(
                player1,
                BettingAction.BET,
                100
        );

        bettingRound.applyAction(
                player2,
                BettingAction.CALL,
                0
        );

        assertThat(seat2.getStack()).isEqualTo(900);

        assertThat(bettingRound.getContribution(player2))
                .isEqualTo(100);

        assertThat(bettingRound.getTotalPot())
                .isEqualTo(200);

        assertThat(bettingRound.getCurrentPlayer())
                .isEqualTo(player3);
    }

    @Test
    void shouldRejectCheckWhenPlayerMustCall() {
        bettingRound.applyAction(
                player1,
                BettingAction.BET,
                100
        );

        assertThatThrownBy(() ->
                bettingRound.applyAction(
                        player2,
                        BettingAction.CHECK,
                        0
                )
        ).isInstanceOf(IllegalStateException.class);

        assertThat(seat2.getStack()).isEqualTo(1000);
    }

    @Test
    void shouldCompleteRoundAfterAllPlayersRespond() {
        bettingRound.applyAction(
                player1,
                BettingAction.BET,
                100
        );

        bettingRound.applyAction(
                player2,
                BettingAction.CALL,
                0
        );

        bettingRound.applyAction(
                player3,
                BettingAction.FOLD,
                0
        );

        assertThat(bettingRound.isComplete()).isTrue();

        assertThat(player3.hasFolded()).isTrue();

        assertThat(bettingRound.getTotalPot())
                .isEqualTo(200);
    }

    @Test
    void shouldRejectActionFromPlayerOutOfTurn() {
        assertThatThrownBy(() ->
                bettingRound.applyAction(
                        player2,
                        BettingAction.CHECK,
                        0
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectBetBelowMinimumWhenNotAllIn() {
        assertThatThrownBy(() ->
                bettingRound.applyAction(
                        player1,
                        BettingAction.BET,
                        50
                )
        ).isInstanceOf(IllegalArgumentException.class);

        assertThat(seat1.getStack()).isEqualTo(1000);
    }

    @Test
    void shouldRegisterAllInAndUpdateParticipation() {
        seat1.removeChips(900);

        bettingRound.applyAction(
                player1,
                BettingAction.ALL_IN,
                0
        );

        assertThat(player1.isAllIn()).isTrue();
        assertThat(seat1.getStack()).isZero();
        assertThat(bettingRound.getCurrentBet()).isEqualTo(100);
        assertThat(bettingRound.getTotalPot()).isEqualTo(100);
    }
}
