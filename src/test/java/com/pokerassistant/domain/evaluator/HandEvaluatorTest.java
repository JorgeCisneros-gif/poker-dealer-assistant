
package com.pokerassistant.domain.evaluator;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HandEvaluatorTest {

    private HandEvaluator evaluator;

    @BeforeEach
    void setUp() {
        evaluator = new HandEvaluator();
    }

    @Test
    void shouldEvaluateHighCard() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.ACE, Suit.SPADES),
                c(Rank.KING, Suit.HEARTS),
                c(Rank.NINE, Suit.CLUBS),
                c(Rank.SEVEN, Suit.DIAMONDS),
                c(Rank.THREE, Suit.SPADES)
        ));

        assertEquals(HandCategory.HIGH_CARD, result.category());
        assertEquals(List.of(14, 13, 9, 7, 3), result.kickers());
    }

    @Test
    void shouldEvaluateOnePair() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.ACE, Suit.SPADES),
                c(Rank.ACE, Suit.HEARTS),
                c(Rank.KING, Suit.CLUBS),
                c(Rank.QUEEN, Suit.DIAMONDS),
                c(Rank.JACK, Suit.SPADES)
        ));

        assertEquals(HandCategory.ONE_PAIR, result.category());
        assertEquals(List.of(14, 13, 12, 11), result.kickers());
    }

    @Test
    void shouldEvaluateTwoPair() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.KING, Suit.SPADES),
                c(Rank.KING, Suit.HEARTS),
                c(Rank.FIVE, Suit.CLUBS),
                c(Rank.FIVE, Suit.DIAMONDS),
                c(Rank.ACE, Suit.SPADES)
        ));

        assertEquals(HandCategory.TWO_PAIR, result.category());
        assertEquals(List.of(13, 5, 14), result.kickers());
    }

    @Test
    void shouldEvaluateThreeOfAKind() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.EIGHT, Suit.SPADES),
                c(Rank.EIGHT, Suit.HEARTS),
                c(Rank.EIGHT, Suit.CLUBS),
                c(Rank.ACE, Suit.DIAMONDS),
                c(Rank.KING, Suit.SPADES)
        ));

        assertEquals(HandCategory.THREE_OF_A_KIND, result.category());
        assertEquals(List.of(8, 14, 13), result.kickers());
    }

    @Test
    void shouldEvaluateStraight() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.FIVE, Suit.SPADES),
                c(Rank.SIX, Suit.HEARTS),
                c(Rank.SEVEN, Suit.CLUBS),
                c(Rank.EIGHT, Suit.DIAMONDS),
                c(Rank.NINE, Suit.SPADES)
        ));

        assertEquals(HandCategory.STRAIGHT, result.category());
        assertEquals(List.of(9), result.kickers());
    }

    @Test
    void shouldEvaluateWheelStraight() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.ACE, Suit.SPADES),
                c(Rank.TWO, Suit.HEARTS),
                c(Rank.THREE, Suit.CLUBS),
                c(Rank.FOUR, Suit.DIAMONDS),
                c(Rank.FIVE, Suit.SPADES)
        ));

        assertEquals(HandCategory.STRAIGHT, result.category());
        assertEquals(List.of(5), result.kickers());
    }

    @Test
    void shouldEvaluateFlush() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.ACE, Suit.HEARTS),
                c(Rank.JACK, Suit.HEARTS),
                c(Rank.NINE, Suit.HEARTS),
                c(Rank.SEVEN, Suit.HEARTS),
                c(Rank.THREE, Suit.HEARTS)
        ));

        assertEquals(HandCategory.FLUSH, result.category());
        assertEquals(List.of(14, 11, 9, 7, 3), result.kickers());
    }

    @Test
    void shouldEvaluateFullHouse() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.QUEEN, Suit.SPADES),
                c(Rank.QUEEN, Suit.HEARTS),
                c(Rank.QUEEN, Suit.CLUBS),
                c(Rank.FOUR, Suit.DIAMONDS),
                c(Rank.FOUR, Suit.SPADES)
        ));

        assertEquals(HandCategory.FULL_HOUSE, result.category());
        assertEquals(List.of(12, 4), result.kickers());
    }

    @Test
    void shouldEvaluateFourOfAKind() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.NINE, Suit.SPADES),
                c(Rank.NINE, Suit.HEARTS),
                c(Rank.NINE, Suit.CLUBS),
                c(Rank.NINE, Suit.DIAMONDS),
                c(Rank.ACE, Suit.SPADES)
        ));

        assertEquals(HandCategory.FOUR_OF_A_KIND, result.category());
        assertEquals(List.of(9, 14), result.kickers());
    }

    @Test
    void shouldEvaluateStraightFlush() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.FIVE, Suit.SPADES),
                c(Rank.SIX, Suit.SPADES),
                c(Rank.SEVEN, Suit.SPADES),
                c(Rank.EIGHT, Suit.SPADES),
                c(Rank.NINE, Suit.SPADES)
        ));

        assertEquals(HandCategory.STRAIGHT_FLUSH, result.category());
        assertEquals(List.of(9), result.kickers());
    }

    @Test
    void shouldSelectBestFiveCardsFromSeven() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.ACE, Suit.SPADES),
                c(Rank.ACE, Suit.HEARTS),
                c(Rank.KING, Suit.CLUBS),
                c(Rank.KING, Suit.DIAMONDS),
                c(Rank.QUEEN, Suit.SPADES),
                c(Rank.JACK, Suit.HEARTS),
                c(Rank.TWO, Suit.CLUBS)
        ));

        assertEquals(HandCategory.TWO_PAIR, result.category());
        assertEquals(List.of(14, 13, 12), result.kickers());
    }

    @Test
    void shouldCompareHandsUsingKickers() {

        HandValue playerA = evaluator.evaluate(List.of(
                c(Rank.ACE, Suit.SPADES),
                c(Rank.ACE, Suit.HEARTS),
                c(Rank.KING, Suit.CLUBS),
                c(Rank.QUEEN, Suit.DIAMONDS),
                c(Rank.JACK, Suit.SPADES)
        ));

        HandValue playerB = evaluator.evaluate(List.of(
                c(Rank.ACE, Suit.CLUBS),
                c(Rank.ACE, Suit.DIAMONDS),
                c(Rank.KING, Suit.HEARTS),
                c(Rank.QUEEN, Suit.CLUBS),
                c(Rank.TEN, Suit.SPADES)
        ));

        assertTrue(playerA.compareTo(playerB) > 0);
    }

    @Test
    void shouldReturnTieWhenHandsHaveSameValue() {

        HandValue playerA = evaluator.evaluate(List.of(
                c(Rank.ACE, Suit.SPADES),
                c(Rank.ACE, Suit.HEARTS),
                c(Rank.KING, Suit.CLUBS),
                c(Rank.QUEEN, Suit.DIAMONDS),
                c(Rank.JACK, Suit.SPADES)
        ));

        HandValue playerB = evaluator.evaluate(List.of(
                c(Rank.ACE, Suit.CLUBS),
                c(Rank.ACE, Suit.DIAMONDS),
                c(Rank.KING, Suit.HEARTS),
                c(Rank.QUEEN, Suit.CLUBS),
                c(Rank.JACK, Suit.HEARTS)
        ));

        assertEquals(0, playerA.compareTo(playerB));
    }

    @Test
    void shouldRejectLessThanFiveCards() {

        assertThrows(
                IllegalArgumentException.class,
                () -> evaluator.evaluate(List.of(
                        c(Rank.ACE, Suit.SPADES),
                        c(Rank.KING, Suit.HEARTS),
                        c(Rank.QUEEN, Suit.CLUBS),
                        c(Rank.JACK, Suit.DIAMONDS)
                ))
        );
    }

    @Test
    void shouldRejectMoreThanSevenCards() {

        assertThrows(
                IllegalArgumentException.class,
                () -> evaluator.evaluate(List.of(
                        c(Rank.ACE, Suit.SPADES),
                        c(Rank.KING, Suit.HEARTS),
                        c(Rank.QUEEN, Suit.CLUBS),
                        c(Rank.JACK, Suit.DIAMONDS),
                        c(Rank.TEN, Suit.SPADES),
                        c(Rank.NINE, Suit.HEARTS),
                        c(Rank.EIGHT, Suit.CLUBS),
                        c(Rank.SEVEN, Suit.DIAMONDS)
                ))
        );
    }

    @Test
    void shouldRejectDuplicateCards() {

        Card aceOfSpades = c(Rank.ACE, Suit.SPADES);

        assertThrows(
                IllegalArgumentException.class,
                () -> evaluator.evaluate(List.of(
                        aceOfSpades,
                        aceOfSpades,
                        c(Rank.KING, Suit.HEARTS),
                        c(Rank.QUEEN, Suit.CLUBS),
                        c(Rank.JACK, Suit.DIAMONDS)
                ))
        );
    }


    @Test
    void shouldSelectBestFlushFromSevenCards() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.ACE, Suit.HEARTS),
                c(Rank.KING, Suit.HEARTS),
                c(Rank.NINE, Suit.HEARTS),
                c(Rank.SEVEN, Suit.HEARTS),
                c(Rank.FIVE, Suit.HEARTS),
                c(Rank.THREE, Suit.HEARTS),
                c(Rank.QUEEN, Suit.CLUBS)
        ));

        assertEquals(HandCategory.FLUSH, result.category());
        assertEquals(List.of(14, 13, 9, 7, 5), result.kickers());
    }

    @Test
    void shouldSelectBestStraightFlushFromSevenCards() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.FIVE, Suit.SPADES),
                c(Rank.SIX, Suit.SPADES),
                c(Rank.SEVEN, Suit.SPADES),
                c(Rank.EIGHT, Suit.SPADES),
                c(Rank.NINE, Suit.SPADES),
                c(Rank.TEN, Suit.SPADES),
                c(Rank.ACE, Suit.HEARTS)
        ));

        assertEquals(HandCategory.STRAIGHT_FLUSH, result.category());
        assertEquals(List.of(10), result.kickers());
    }

    @Test
    void shouldSelectBestFullHouseWhenTwoThreeOfAKindExist() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.QUEEN, Suit.SPADES),
                c(Rank.QUEEN, Suit.HEARTS),
                c(Rank.QUEEN, Suit.CLUBS),
                c(Rank.JACK, Suit.SPADES),
                c(Rank.JACK, Suit.HEARTS),
                c(Rank.JACK, Suit.CLUBS),
                c(Rank.TWO, Suit.DIAMONDS)
        ));

        assertEquals(HandCategory.FULL_HOUSE, result.category());
        assertEquals(List.of(12, 11), result.kickers());
    }

    @Test
    void shouldSelectHighestStraightFromSevenCards() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.ACE, Suit.SPADES),
                c(Rank.TWO, Suit.HEARTS),
                c(Rank.THREE, Suit.CLUBS),
                c(Rank.FOUR, Suit.DIAMONDS),
                c(Rank.FIVE, Suit.SPADES),
                c(Rank.SIX, Suit.HEARTS),
                c(Rank.KING, Suit.CLUBS)
        ));

        assertEquals(HandCategory.STRAIGHT, result.category());
        assertEquals(List.of(6), result.kickers());
    }


    private Card c(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }
}
