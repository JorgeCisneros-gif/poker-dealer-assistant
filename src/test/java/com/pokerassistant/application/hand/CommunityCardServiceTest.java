
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommunityCardServiceTest {

    private final CommunityCardService service =
            new CommunityCardService();

    @Test
    void shouldDealFlopAndMoveGameToFlopStage() {
        Game game = createGame();

        service.dealFlop(
                game,
                List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.KING, Suit.SPADES),
                        card(Rank.QUEEN, Suit.SPADES)
                )
        );

        assertThat(game.getStage()).isEqualTo(Game.Stage.FLOP);
        assertThat(game.getCommunityCards()).hasSize(3);
    }

    @Test
    void shouldDealTurnAndMoveGameToTurnStage() {
        Game game = createGameWithFlop();

        service.dealTurn(
                game,
                card(Rank.TEN, Suit.HEARTS)
        );

        assertThat(game.getStage()).isEqualTo(Game.Stage.TURN);
        assertThat(game.getCommunityCards()).hasSize(4);
    }

    @Test
    void shouldDealRiverAndMoveGameToRiverStage() {
        Game game = createGameWithTurn();

        service.dealRiver(
                game,
                card(Rank.TWO, Suit.CLUBS)
        );

        assertThat(game.getStage()).isEqualTo(Game.Stage.RIVER);
        assertThat(game.getCommunityCards()).hasSize(5);
    }

    @Test
    void shouldRejectFlopWithWrongNumberOfCards() {
        Game game = createGame();

        assertThatThrownBy(() ->
                service.dealFlop(
                        game,
                        List.of(card(Rank.ACE, Suit.SPADES))
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectDuplicateCardsInFlop() {
        Game game = createGame();

        Card ace = card(Rank.ACE, Suit.SPADES);

        assertThatThrownBy(() ->
                service.dealFlop(
                        game,
                        List.of(
                                ace,
                                ace,
                                card(Rank.QUEEN, Suit.SPADES)
                        )
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectCardAlreadyOnBoard() {
        Game game = createGameWithFlop();

        assertThatThrownBy(() ->
                service.dealTurn(
                        game,
                        card(Rank.ACE, Suit.SPADES)
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectTurnBeforeFlop() {
        Game game = createGame();

        assertThatThrownBy(() ->
                service.dealTurn(
                        game,
                        card(Rank.TEN, Suit.HEARTS)
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectRiverBeforeTurn() {
        Game game = createGameWithFlop();

        assertThatThrownBy(() ->
                service.dealRiver(
                        game,
                        card(Rank.TWO, Suit.CLUBS)
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectNullGame() {
        assertThatThrownBy(() ->
                service.dealFlop(null, List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.KING, Suit.SPADES),
                        card(Rank.QUEEN, Suit.SPADES)
                ))
        ).isInstanceOf(NullPointerException.class);
    }

    private Game createGame() {
        Game game = new Game(1);

        game.addParticipant(new PlayerParticipation(
                new Player("Jorge"), 1
        ));

        game.addParticipant(new PlayerParticipation(
                new Player("Carlos"), 2
        ));

        return game;
    }

    private Game createGameWithFlop() {
        Game game = createGame();

        service.dealFlop(
                game,
                List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.KING, Suit.SPADES),
                        card(Rank.QUEEN, Suit.SPADES)
                )
        );

        return game;
    }

    private Game createGameWithTurn() {
        Game game = createGameWithFlop();

        service.dealTurn(
                game,
                card(Rank.TEN, Suit.HEARTS)
        );

        return game;
    }

    private Card card(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }
}
