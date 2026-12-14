
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.pot.Pot;
import com.pokerassistant.domain.pot.PotManager;
import com.pokerassistant.domain.result.HandResult;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

class FoldSettlementServiceTest {

    private final FoldSettlementService service =
            new FoldSettlementService();

    @Test
    void shouldAwardPotToLastRemainingPlayer() {
        Game game = completedByFold();

        Pot pot = new Pot(
                1,
                300,
                Set.of(1, 2, 3),
                Set.of(1)
        );

        HandResult result = service.resolve(
                game,
                new PotManager.PotCalculation(
                        List.of(pot),
                        Map.of()
                )
        );

        assertThat(result.getPayouts())
                .containsEntry(1, 300L);

        assertThat(result.getWinnerSeatNumbers())
                .containsExactly(1);

        assertThat(result.getTotalDistributed())
                .isEqualTo(300);
    }

    @Test
    void shouldAwardMainPotAndSidePotToLastRemainingPlayer() {
        Game game = completedByFold();

        Pot mainPot = new Pot(
                1,
                300,
                Set.of(1, 2, 3),
                Set.of(1)
        );

        Pot sidePot = new Pot(
                2,
                100,
                Set.of(1, 2),
                Set.of(1)
        );

        HandResult result = service.resolve(
                game,
                new PotManager.PotCalculation(
                        List.of(mainPot, sidePot),
                        Map.of()
                )
        );

        assertThat(result.getPayouts())
                .containsEntry(1, 400L);

        assertThat(result.getAwards())
                .hasSize(2);

        assertThat(result.getTotalDistributed())
                .isEqualTo(400);
    }

    @Test
    void shouldIncludeUncalledContributionRefunds() {
        Game game = completedByFold();

        Pot pot = new Pot(
                1,
                300,
                Set.of(1, 2),
                Set.of(1)
        );

        HandResult result = service.resolve(
                game,
                new PotManager.PotCalculation(
                        List.of(pot),
                        Map.of(3, 50L)
                )
        );

        assertThat(result.getPayouts())
                .containsEntry(1, 300L)
                .containsEntry(3, 50L);

        assertThat(result.getRefunds())
                .containsEntry(3, 50L);

        assertThat(result.getWinnerSeatNumbers())
                .containsExactly(1)
                .doesNotContain(3);
    }

    @Test
    void shouldRejectGameNotCompleted() {
        Game game = new Game(1);

        game.addParticipant(
                new PlayerParticipation(new Player("Player 1"), 1)
        );

        game.addParticipant(
                new PlayerParticipation(new Player("Player 2"), 2)
        );

        PotManager.PotCalculation calculation =
                new PotManager.PotCalculation(
                        List.of(),
                        Map.of()
                );

        assertThatThrownBy(() ->
                service.resolve(game, calculation)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectPotWhereWinnerIsNotEligible() {
        Game game = completedByFold();

        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(2)
        );

        PotManager.PotCalculation calculation =
                new PotManager.PotCalculation(
                        List.of(pot),
                        Map.of()
                );

        assertThatThrownBy(() ->
                service.resolve(game, calculation)
        ).isInstanceOf(IllegalStateException.class);
    }

    private Game completedByFold() {
        Game game = new Game(1);

        PlayerParticipation player1 =
                new PlayerParticipation(new Player("Player 1"), 1);

        PlayerParticipation player2 =
                new PlayerParticipation(new Player("Player 2"), 2);

        PlayerParticipation player3 =
                new PlayerParticipation(new Player("Player 3"), 3);

        game.addParticipant(player1);
        game.addParticipant(player2);
        game.addParticipant(player3);

        player2.fold();
        player3.fold();

        game.completeByFold();

        return game;
    }
}
