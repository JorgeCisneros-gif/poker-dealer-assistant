
package com.pokerassistant.domain.pot;

import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PotManagerTest {

    private PotManager potManager;

    private PlayerParticipation playerA;
    private PlayerParticipation playerB;
    private PlayerParticipation playerC;
    private PlayerParticipation playerD;

    @BeforeEach
    void setUp() {
        potManager = new PotManager();

        playerA = new PlayerParticipation(new Player("A"), 1);
        playerB = new PlayerParticipation(new Player("B"), 2);
        playerC = new PlayerParticipation(new Player("C"), 3);
        playerD = new PlayerParticipation(new Player("D"), 4);
    }

    @Test
    void shouldCalculateMainPotAndSidePot() {
        playerD.fold();

        PotManager.PotCalculation result =
                potManager.calculatePots(
                        Map.of(
                                1, 100L,
                                2, 250L,
                                3, 250L,
                                4, 250L
                        ),
                        List.of(playerA, playerB, playerC, playerD)
                );

        assertThat(result.pots()).hasSize(2);

        Pot mainPot = result.pots().get(0);
        Pot sidePot = result.pots().get(1);

        assertThat(mainPot).isInstanceOf(Pot.class);
        assertThat(mainPot.getAmount()).isEqualTo(400);
        assertThat(mainPot.getContributorSeatNumbers())
                .containsExactlyInAnyOrder(1, 2, 3, 4);
        assertThat(mainPot.getEligibleSeatNumbers())
                .containsExactlyInAnyOrder(1, 2, 3);

        assertThat(sidePot).isInstanceOf(SidePot.class);
        assertThat(sidePot.getAmount()).isEqualTo(450);
        assertThat(sidePot.getContributorSeatNumbers())
                .containsExactlyInAnyOrder(2, 3, 4);
        assertThat(sidePot.getEligibleSeatNumbers())
                .containsExactlyInAnyOrder(2, 3);

        assertThat(result.getTotalPotAmount()).isEqualTo(850);
        assertThat(result.getTotalRefundAmount()).isZero();
    }

    @Test
    void shouldReturnUncalledContribution() {
        PotManager.PotCalculation result =
                potManager.calculatePots(
                        Map.of(
                                1, 100L,
                                2, 100L,
                                3, 150L
                        ),
                        List.of(playerA, playerB, playerC)
                );

        assertThat(result.pots()).hasSize(1);
        assertThat(result.pots().get(0).getAmount()).isEqualTo(300);

        assertThat(result.refunds())
                .containsEntry(3, 50L);

        assertThat(result.getTotalPotAmount()).isEqualTo(300);
        assertThat(result.getTotalRefundAmount()).isEqualTo(50);
    }

    @Test
    void shouldExcludeFoldedPlayerFromEligibility() {
        playerB.fold();

        PotManager.PotCalculation result =
                potManager.calculatePots(
                        Map.of(
                                1, 100L,
                                2, 100L,
                                3, 100L
                        ),
                        List.of(playerA, playerB, playerC)
                );

        Pot pot = result.pots().get(0);

        assertThat(pot.getContributorSeatNumbers())
                .containsExactlyInAnyOrder(1, 2, 3);

        assertThat(pot.getEligibleSeatNumbers())
                .containsExactlyInAnyOrder(1, 3);
    }

    @Test
    void shouldRejectUnknownSeatContribution() {
        assertThatThrownBy(() ->
                potManager.calculatePots(
                        Map.of(99, 100L),
                        List.of(playerA, playerB)
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNegativeContribution() {
        assertThatThrownBy(() ->
                potManager.calculatePots(
                        Map.of(
                                1, -100L,
                                2, 100L
                        ),
                        List.of(playerA, playerB)
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }
}
