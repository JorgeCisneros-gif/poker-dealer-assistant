
package com.pokerassistant.domain.result;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.evaluator.HandEvaluator;
import com.pokerassistant.domain.pot.Pot;
import com.pokerassistant.domain.pot.PotManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HandResultTest {

    private HandEvaluator handEvaluator;

    @BeforeEach
    void setUp() {
        handEvaluator = new HandEvaluator();
    }

    @Test
    void shouldDetermineSingleWinner() {
        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(1, 2)
        );

        PotManager.PotCalculation calculation =
                new PotManager.PotCalculation(
                        List.of(pot),
                        Map.of()
                );

        Map<Integer, List<Card>> holeCards = Map.of(
                1, List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.ACE, Suit.CLUBS)
                ),
                2, List.of(
                        card(Rank.KING, Suit.SPADES),
                        card(Rank.KING, Suit.CLUBS)
                )
        );

        List<Card> communityCards = List.of(
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.DIAMONDS),
                card(Rank.SEVEN, Suit.CLUBS),
                card(Rank.NINE, Suit.SPADES),
                card(Rank.JACK, Suit.HEARTS)
        );

        HandResult result = HandResult.resolve(
                calculation,
                holeCards,
                communityCards,
                1,
                handEvaluator
        );

        assertThat(result.getPayouts())
                .containsEntry(1, 200L)
                .doesNotContainKey(2);

        assertThat(result.getTotalDistributed()).isEqualTo(200);
    }

    @Test
    void shouldSplitPotWhenPlayersTie() {
        Pot pot = new Pot(
                1,
                101,
                Set.of(1, 3),
                Set.of(1, 3)
        );

        PotManager.PotCalculation calculation =
                new PotManager.PotCalculation(
                        List.of(pot),
                        Map.of()
                );

        Map<Integer, List<Card>> holeCards = Map.of(
                1, List.of(
                        card(Rank.TWO, Suit.CLUBS),
                        card(Rank.THREE, Suit.CLUBS)
                ),
                3, List.of(
                        card(Rank.FOUR, Suit.DIAMONDS),
                        card(Rank.FIVE, Suit.DIAMONDS)
                )
        );

        List<Card> communityCards = List.of(
                card(Rank.TEN, Suit.HEARTS),
                card(Rank.JACK, Suit.HEARTS),
                card(Rank.QUEEN, Suit.HEARTS),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.ACE, Suit.HEARTS)
        );

        HandResult result = HandResult.resolve(
                calculation,
                holeCards,
                communityCards,
                1,
                handEvaluator
        );

        assertThat(result.getPayouts())
                .containsEntry(3, 51L)
                .containsEntry(1, 50L);

        assertThat(result.getTotalDistributed()).isEqualTo(101);
    }

    @Test
    void shouldRejectMissingHoleCards() {
        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(1, 2)
        );

        PotManager.PotCalculation calculation =
                new PotManager.PotCalculation(
                        List.of(pot),
                        Map.of()
                );

        Map<Integer, List<Card>> holeCards = Map.of(
                1, List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.ACE, Suit.CLUBS)
                )
        );

        List<Card> communityCards = List.of(
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.DIAMONDS),
                card(Rank.SEVEN, Suit.CLUBS),
                card(Rank.NINE, Suit.SPADES),
                card(Rank.JACK, Suit.HEARTS)
        );

        assertThatThrownBy(() ->
                HandResult.resolve(
                        calculation,
                        holeCards,
                        communityCards,
                        1,
                        handEvaluator
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectInvalidCommunityCardCount() {
        Pot pot = new Pot(
                1,
                200,
                Set.of(1),
                Set.of(1)
        );

        PotManager.PotCalculation calculation =
                new PotManager.PotCalculation(
                        List.of(pot),
                        Map.of()
                );

        Map<Integer, List<Card>> holeCards = Map.of(
                1, List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.ACE, Suit.CLUBS)
                )
        );

        List<Card> communityCards = List.of(
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.DIAMONDS),
                card(Rank.SEVEN, Suit.CLUBS)
        );

        assertThatThrownBy(() ->
                HandResult.resolve(
                        calculation,
                        holeCards,
                        communityCards,
                        1,
                        handEvaluator
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    private Card card(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }
}
