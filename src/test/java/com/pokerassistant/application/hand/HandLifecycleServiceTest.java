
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
    @Test
    void shouldValidateHandIntegrityBeforeShowdownResolution() {
        HandIntegrityValidator validator =
                new HandIntegrityValidator() {
                    @Override
                    public void validateForShowdown(
                            Game game,
                            java.util.Map<Integer, Long> contributions,
                            com.pokerassistant.domain.pot.PotManager.PotCalculation calculation
                    ) {
                        throw new IllegalStateException(
                                "Integrity validation invoked"
                        );
                    }
                };

        HandLifecycleService serviceWithValidator =
                new HandLifecycleService(
                        new HandSetupService(),
                        new HandProgressionService(),
                        new HandRunoutService(),
                        new ShowdownService(),
                        new HandSettlementService(),
                        new com.pokerassistant.domain.pot.PotManager(),
                        new FoldSettlementService(),
                        validator
                );

        PokerTable table = createTable();

        HandLifecycleService.HandSession session =
                serviceWithValidator.startHand(
                        1,
                        table,
                        new BlindStructure(5, 10, 0),
                        BettingRound.BettingStructure.NO_LIMIT,
                        10
                );

        session.game().dealFlop(
                new com.pokerassistant.domain.card.Card(
                        com.pokerassistant.domain.card.Rank.TWO,
                        com.pokerassistant.domain.card.Suit.HEARTS
                ),
                new com.pokerassistant.domain.card.Card(
                        com.pokerassistant.domain.card.Rank.THREE,
                        com.pokerassistant.domain.card.Suit.DIAMONDS
                ),
                new com.pokerassistant.domain.card.Card(
                        com.pokerassistant.domain.card.Rank.FOUR,
                        com.pokerassistant.domain.card.Suit.CLUBS
                )
        );

        session.game().dealTurn(
                new com.pokerassistant.domain.card.Card(
                        com.pokerassistant.domain.card.Rank.FIVE,
                        com.pokerassistant.domain.card.Suit.SPADES
                )
        );

        session.game().dealRiver(
                new com.pokerassistant.domain.card.Card(
                        com.pokerassistant.domain.card.Rank.SIX,
                        com.pokerassistant.domain.card.Suit.HEARTS
                )
        );

        session.game().beginShowdown();

        assertThatThrownBy(() ->
                serviceWithValidator.resolveAndSettle(
                        session,
                        java.util.Map.of()
                )
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Integrity validation invoked");
    }
}
