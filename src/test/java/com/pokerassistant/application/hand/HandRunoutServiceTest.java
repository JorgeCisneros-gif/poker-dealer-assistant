
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingAction;
import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.table.Seat;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class HandRunoutServiceTest {

    private final HandRunoutService service =
            new HandRunoutService();

    @Test
    void shouldCompleteRunoutFromPreFlop() {
        TestHand hand = createAllInHand();

        Game.Stage result = service.completeRunout(
                hand.game(),
                hand.bettingRound(),
                remainingCards()
        );

        assertThat(result).isEqualTo(Game.Stage.SHOWDOWN);
        assertThat(hand.game().getCommunityCards()).hasSize(5);
    }

    @Test
    void shouldCompleteRunoutFromFlop() {
        TestHand hand = createAllInHand();

        hand.game().dealFlop(
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.DIAMONDS),
                card(Rank.SEVEN, Suit.CLUBS)
        );

        List<Card> remaining = List.of(
                card(Rank.NINE, Suit.SPADES),
                card(Rank.JACK, Suit.HEARTS)
        );

        Game.Stage result = service.completeRunout(
                hand.game(),
                hand.bettingRound(),
                remaining
        );

        assertThat(result).isEqualTo(Game.Stage.SHOWDOWN);
        assertThat(hand.game().getCommunityCards()).hasSize(5);
    }

    @Test
    void shouldRejectRunoutWhenBettingRoundIsNotComplete() {
        TestHand hand = createActiveHand();

        assertThatThrownBy(() ->
                service.completeRunout(
                        hand.game(),
                        hand.bettingRound(),
                        remainingCards()
                )
        ).isInstanceOf(IllegalStateException.class);

        assertThat(hand.game().getCommunityCards()).isEmpty();
    }

    @Test
    void shouldRejectRunoutWhenPlayersCanStillBet() {
        TestHand hand = createCheckedHand();

        assertThatThrownBy(() ->
                service.completeRunout(
                        hand.game(),
                        hand.bettingRound(),
                        remainingCards()
                )
        ).isInstanceOf(IllegalStateException.class);

        assertThat(hand.game().getCommunityCards()).isEmpty();
    }

    @Test
    void shouldRejectIncorrectNumberOfRemainingCards() {
        TestHand hand = createAllInHand();

        assertThatThrownBy(() ->
                service.completeRunout(
                        hand.game(),
                        hand.bettingRound(),
                        remainingCards().subList(0, 3)
                )
        ).isInstanceOf(IllegalArgumentException.class);

        assertThat(hand.game().getCommunityCards()).isEmpty();
    }

    @Test
    void shouldRejectDuplicateCommunityCards() {
        TestHand hand = createAllInHand();

        List<Card> cards = List.of(
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.SEVEN, Suit.CLUBS),
                card(Rank.NINE, Suit.SPADES),
                card(Rank.JACK, Suit.HEARTS)
        );

        assertThatThrownBy(() ->
                service.completeRunout(
                        hand.game(),
                        hand.bettingRound(),
                        cards
                )
        ).isInstanceOf(IllegalArgumentException.class);

        assertThat(hand.game().getCommunityCards()).isEmpty();
    }

    private TestHand createAllInHand() {
        TestHand hand = createActiveHand();

        hand.bettingRound().applyAction(
                hand.player1(),
                BettingAction.ALL_IN,
                0
        );

        hand.bettingRound().applyAction(
                hand.player2(),
                BettingAction.CALL,
                0
        );

        assertThat(hand.bettingRound().isComplete()).isTrue();

        return hand;
    }

    private TestHand createCheckedHand() {
        TestHand hand = createActiveHand();

        hand.bettingRound().applyAction(
                hand.player1(),
                BettingAction.CHECK,
                0
        );

        hand.bettingRound().applyAction(
                hand.player2(),
                BettingAction.CHECK,
                0
        );

        return hand;
    }

    private TestHand createActiveHand() {
        Game game = new Game(1);

        Player player1 = new Player("Player 1");
        Player player2 = new Player("Player 2");

        PlayerParticipation participation1 =
                new PlayerParticipation(player1, 1);

        PlayerParticipation participation2 =
                new PlayerParticipation(player2, 2);

        game.addParticipant(participation1);
        game.addParticipant(participation2);

        Seat seat1 = new Seat(1);
        Seat seat2 = new Seat(2);

        seat1.occupy(player1, 100);
        seat2.occupy(player2, 100);

        BettingRound bettingRound = new BettingRound(
                List.of(participation1, participation2),
                Map.of(
                        1, seat1,
                        2, seat2
                ),
                BettingRound.BettingStructure.NO_LIMIT,
                10,
                0,
                1
        );

        return new TestHand(
                game,
                bettingRound,
                participation1,
                participation2
        );
    }

    private List<Card> remainingCards() {
        return List.of(
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.DIAMONDS),
                card(Rank.SEVEN, Suit.CLUBS),
                card(Rank.NINE, Suit.SPADES),
                card(Rank.JACK, Suit.HEARTS)
        );
    }

    private Card card(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }

    private record TestHand(
            Game game,
            BettingRound bettingRound,
            PlayerParticipation player1,
            PlayerParticipation player2
    ) {
    }
}
