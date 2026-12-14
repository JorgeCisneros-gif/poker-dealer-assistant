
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

class CardInputServiceTest {

    private final CardInputService service = new CardInputService();

    @Test
    void shouldRegisterHoleCardsWhenGameIsAtShowdown() {
        Game game = createGameAtShowdown();

        List<Card> cards = List.of(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.SPADES)
        );

        service.registerHoleCards(game, 1, cards);

        assertThat(service.getHoleCards(1)).containsExactlyElementsOf(cards);
    }

    @Test
    void shouldRejectHoleCardsBeforeShowdown() {
        Game game = createGame();

        assertThatThrownBy(() ->
                service.registerHoleCards(
                        game,
                        1,
                        List.of(
                                card(Rank.ACE, Suit.SPADES),
                                card(Rank.KING, Suit.SPADES)
                        )
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectUnknownSeat() {
        Game game = createGameAtShowdown();

        assertThatThrownBy(() ->
                service.registerHoleCards(
                        game,
                        10,
                        List.of(
                                card(Rank.ACE, Suit.SPADES),
                                card(Rank.KING, Suit.SPADES)
                        )
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectDuplicateRegistration() {
        Game game = createGameAtShowdown();

        List<Card> cards = List.of(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.SPADES)
        );

        service.registerHoleCards(game, 1, cards);

        assertThatThrownBy(() ->
                service.registerHoleCards(game, 1, cards)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectCardsAlreadyPresentOnBoard() {
        Game game = createGameAtShowdown();

        Card ace = card(Rank.ACE, Suit.SPADES);

        service.registerHoleCards(game, 1, List.of(
                ace,
                card(Rank.KING, Suit.SPADES)
        ));

        assertThatThrownBy(() ->
                service.registerHoleCards(game, 2, List.of(
                        ace,
                        card(Rank.QUEEN, Suit.SPADES)
                ))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldReturnImmutableCardCollections() {
        Game game = createGameAtShowdown();

        service.registerHoleCards(game, 1, List.of(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.SPADES)
        ));

        assertThatThrownBy(() ->
                service.getHoleCards(1).add(
                        card(Rank.QUEEN, Suit.SPADES)
                )
        ).isInstanceOf(UnsupportedOperationException.class);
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
