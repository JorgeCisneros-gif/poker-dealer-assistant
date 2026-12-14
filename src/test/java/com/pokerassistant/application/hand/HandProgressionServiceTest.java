
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingAction;
import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.table.PokerTable;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HandProgressionServiceTest {

    private final HandProgressionService service =
            new HandProgressionService();

    @Test
    void shouldAdvanceFromPreFlopToFlop() {
        HandSetupService.HandSetup setup = createSetup();

        completePreFlop(setup);

        Game.Stage stage = service.advance(
                setup.game(),
                setup.bettingRound(),
                flopCards()
        );

        assertThat(stage).isEqualTo(Game.Stage.FLOP);
        assertThat(setup.game().getCommunityCards()).hasSize(3);
    }

    @Test
    void shouldAdvanceFromFlopToTurn() {
        Game game = createGameWithFlop();
        BettingRound round = createCompletedRound();

        Game.Stage stage = service.advance(
                game,
                round,
                List.of(card(Rank.TEN, Suit.HEARTS))
        );

        assertThat(stage).isEqualTo(Game.Stage.TURN);
        assertThat(game.getCommunityCards()).hasSize(4);
    }

    @Test
    void shouldAdvanceFromTurnToRiver() {
        Game game = createGameWithTurn();
        BettingRound round = createCompletedRound();

        Game.Stage stage = service.advance(
                game,
                round,
                List.of(card(Rank.TWO, Suit.CLUBS))
        );

        assertThat(stage).isEqualTo(Game.Stage.RIVER);
        assertThat(game.getCommunityCards()).hasSize(5);
    }

    @Test
    void shouldAdvanceFromRiverToShowdown() {
        Game game = createGameWithRiver();
        BettingRound round = createCompletedRound();

        Game.Stage stage = service.advance(
                game,
                round,
                List.of()
        );

        assertThat(stage).isEqualTo(Game.Stage.SHOWDOWN);
    }

    @Test
    void shouldCompleteHandWhenOnlyOnePlayerRemains() {
        Game game = new Game(1);

        PlayerParticipation first =
                new PlayerParticipation(new Player("Jorge"), 1);

        PlayerParticipation second =
                new PlayerParticipation(new Player("Carlos"), 2);

        game.addParticipant(first);
        game.addParticipant(second);

        second.fold();

        BettingRound round = createCompletedRound();

        Game.Stage stage = service.advance(
                game,
                round,
                List.of()
        );

        assertThat(stage).isEqualTo(Game.Stage.COMPLETED);
    }

    @Test
    void shouldRejectAdvancingWhenBettingRoundIsIncomplete() {
        HandSetupService.HandSetup setup = createSetup();

        assertThatThrownBy(() ->
                service.advance(
                        setup.game(),
                        setup.bettingRound(),
                        flopCards()
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectFlopWithWrongNumberOfCards() {
        HandSetupService.HandSetup setup = createSetup();

        completePreFlop(setup);

        assertThatThrownBy(() ->
                service.advance(
                        setup.game(),
                        setup.bettingRound(),
                        List.of(card(Rank.ACE, Suit.SPADES))
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectTurnWithMultipleCards() {
        Game game = createGameWithFlop();
        BettingRound round = createCompletedRound();

        assertThatThrownBy(() ->
                service.advance(
                        game,
                        round,
                        flopCards()
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectCardsWhenAdvancingToShowdown() {
        Game game = createGameWithRiver();
        BettingRound round = createCompletedRound();

        assertThatThrownBy(() ->
                service.advance(
                        game,
                        round,
                        List.of(card(Rank.TWO, Suit.CLUBS))
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    private HandSetupService.HandSetup createSetup() {
        PokerTable table = new PokerTable(6);

        table.seatPlayer(1, new Player("Jorge"), 1000);
        table.seatPlayer(2, new Player("Carlos"), 1000);
        table.seatPlayer(3, new Player("Pedro"), 1000);
        table.setDealerButton(1);

        return new HandSetupService().prepareHand(
                1,
                table,
                new com.pokerassistant.domain.betting.BlindStructure(
                        10, 20, 0
                ),
                BettingRound.BettingStructure.NO_LIMIT
        );
    }

    @Test
    void shouldContinueDealingCommunityCardsWhenAllPlayersAreAllIn() {

        Game game = createGame();

        PlayerParticipation first = game.getParticipants().get(0);
        PlayerParticipation second = game.getParticipants().get(1);

        first.goAllIn();
        second.goAllIn();

        BettingRound round = createCompletedRound();

        Game.Stage flopStage = service.advance(
                game,
                round,
                flopCards()
        );

        assertThat(flopStage).isEqualTo(Game.Stage.FLOP);

        Game.Stage turnStage = service.advance(
                game,
                round,
                List.of(card(Rank.TEN, Suit.HEARTS))
        );

        assertThat(turnStage).isEqualTo(Game.Stage.TURN);

        Game.Stage riverStage = service.advance(
                game,
                round,
                List.of(card(Rank.TWO, Suit.CLUBS))
        );

        assertThat(riverStage).isEqualTo(Game.Stage.RIVER);

        Game.Stage showdownStage = service.advance(
                game,
                round,
                List.of()
        );

        assertThat(showdownStage).isEqualTo(Game.Stage.SHOWDOWN);

        assertThat(game.getCommunityCards()).hasSize(5);
    }


    private void completePreFlop(
            HandSetupService.HandSetup setup
    ) {
        BettingRound round = setup.bettingRound();

        round.applyAction(
                findParticipant(setup, 1),
                BettingAction.CALL,
                0
        );

        round.applyAction(
                findParticipant(setup, 2),
                BettingAction.CALL,
                0
        );

        round.applyAction(
                findParticipant(setup, 3),
                BettingAction.CHECK,
                0
        );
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

    private Game createGameWithFlop() {
        Game game = createGame();

        game.dealFlop(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.SPADES),
                card(Rank.QUEEN, Suit.SPADES)
        );

        return game;
    }

    private Game createGameWithTurn() {
        Game game = createGameWithFlop();

        game.dealTurn(card(Rank.TEN, Suit.HEARTS));

        return game;
    }

    private Game createGameWithRiver() {
        Game game = createGameWithTurn();

        game.dealRiver(card(Rank.TWO, Suit.CLUBS));

        return game;
    }

    private Game createGame() {
        Game game = new Game(1);

        game.addParticipant(
                new PlayerParticipation(new Player("Jorge"), 1)
        );

        game.addParticipant(
                new PlayerParticipation(new Player("Carlos"), 2)
        );

        return game;
    }

    private BettingRound createCompletedRound() {
        Player first = new Player("Player 1");
        Player second = new Player("Player 2");

        PlayerParticipation p1 =
                new PlayerParticipation(first, 1);

        PlayerParticipation p2 =
                new PlayerParticipation(second, 2);

        com.pokerassistant.domain.table.Seat s1 =
                new com.pokerassistant.domain.table.Seat(1);

        com.pokerassistant.domain.table.Seat s2 =
                new com.pokerassistant.domain.table.Seat(2);

        s1.occupy(first, 1000);
        s2.occupy(second, 1000);

        BettingRound round = new BettingRound(
                List.of(p1, p2),
                java.util.Map.of(1, s1, 2, s2),
                BettingRound.BettingStructure.NO_LIMIT,
                20,
                0,
                1
        );

        round.applyAction(p1, BettingAction.CHECK, 0);
        round.applyAction(p2, BettingAction.CHECK, 0);

        return round;
    }

    private List<Card> flopCards() {
        return List.of(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.SPADES),
                card(Rank.QUEEN, Suit.SPADES)
        );
    }

    private Card card(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }
}
