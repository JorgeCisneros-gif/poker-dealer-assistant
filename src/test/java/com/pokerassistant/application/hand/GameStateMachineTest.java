
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

class GameStateMachineTest {

    private final GameStateMachine stateMachine =
            new GameStateMachine();

    @Test
    void shouldReturnInitialStage() {
        Game game = createGame();

        assertThat(stateMachine.getCurrentStage(game))
                .isEqualTo(Game.Stage.PRE_FLOP);
    }

    @Test
    void shouldCompleteShowdown() {
        Game game = createGameAtShowdown();

        stateMachine.completeShowdown(game);

        assertThat(game.getStage()).isEqualTo(Game.Stage.COMPLETED);
        assertThat(stateMachine.isCompleted(game)).isTrue();
    }

    @Test
    void shouldRejectShowdownCompletionBeforeShowdown() {
        Game game = createGame();

        assertThatThrownBy(() ->
                stateMachine.completeShowdown(game)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldCompleteGameWhenOnlyOnePlayerRemains() {
        Game game = createGame();

        game.getParticipants().get(1).fold();

        stateMachine.completeByFold(game);

        assertThat(game.getStage()).isEqualTo(Game.Stage.COMPLETED);
        assertThat(stateMachine.isCompleted(game)).isTrue();
    }

    @Test
    void shouldRejectFoldCompletionWhenMultiplePlayersRemain() {
        Game game = createGame();

        assertThatThrownBy(() ->
                stateMachine.completeByFold(game)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectNullGame() {
        assertThatThrownBy(() ->
                stateMachine.getCurrentStage(null)
        ).isInstanceOf(NullPointerException.class);
    }

    private Game createGame() {
        Game game = new Game(1);

        game.addParticipant(new PlayerParticipation(
                new Player("Player 1"), 1
        ));

        game.addParticipant(new PlayerParticipation(
                new Player("Player 2"), 2
        ));

        return game;
    }

    private Game createGameAtShowdown() {
        Game game = createGame();

        game.dealFlop(
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.HEARTS),
                card(Rank.FOUR, Suit.HEARTS)
        );

        game.dealTurn(card(Rank.FIVE, Suit.HEARTS));
        game.dealRiver(card(Rank.SIX, Suit.HEARTS));
        game.beginShowdown();

        return game;
    }

    private Card card(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }
}
