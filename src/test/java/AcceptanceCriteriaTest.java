import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.evaluator.HandCategory;
import com.pokerassistant.domain.evaluator.HandEvaluator;
import com.pokerassistant.domain.evaluator.HandValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AcceptanceCriteriaTest {

    private HandEvaluator evaluator;

    @BeforeEach
    void setUp() {
        evaluator = new HandEvaluator();
    }

    // =====================================================
    // CRITERION 1: RECOGNIZE ALL HAND CATEGORIES
    // =====================================================

    @Test
    void shouldRecognizeAllNineHandCategories() {

        assertCategory(
                HandCategory.HIGH_CARD,
                c(Rank.ACE, Suit.SPADES),
                c(Rank.KING, Suit.HEARTS),
                c(Rank.NINE, Suit.CLUBS),
                c(Rank.SEVEN, Suit.DIAMONDS),
                c(Rank.THREE, Suit.SPADES)
        );

        assertCategory(
                HandCategory.ONE_PAIR,
                c(Rank.ACE, Suit.SPADES),
                c(Rank.ACE, Suit.HEARTS),
                c(Rank.KING, Suit.CLUBS),
                c(Rank.QUEEN, Suit.DIAMONDS),
                c(Rank.JACK, Suit.SPADES)
        );

        assertCategory(
                HandCategory.TWO_PAIR,
                c(Rank.KING, Suit.SPADES),
                c(Rank.KING, Suit.HEARTS),
                c(Rank.FIVE, Suit.CLUBS),
                c(Rank.FIVE, Suit.DIAMONDS),
                c(Rank.ACE, Suit.SPADES)
        );

        assertCategory(
                HandCategory.THREE_OF_A_KIND,
                c(Rank.EIGHT, Suit.SPADES),
                c(Rank.EIGHT, Suit.HEARTS),
                c(Rank.EIGHT, Suit.CLUBS),
                c(Rank.ACE, Suit.DIAMONDS),
                c(Rank.KING, Suit.SPADES)
        );

        assertCategory(
                HandCategory.STRAIGHT,
                c(Rank.FIVE, Suit.SPADES),
                c(Rank.SIX, Suit.HEARTS),
                c(Rank.SEVEN, Suit.CLUBS),
                c(Rank.EIGHT, Suit.DIAMONDS),
                c(Rank.NINE, Suit.SPADES)
        );

        assertCategory(
                HandCategory.FLUSH,
                c(Rank.ACE, Suit.HEARTS),
                c(Rank.JACK, Suit.HEARTS),
                c(Rank.NINE, Suit.HEARTS),
                c(Rank.SEVEN, Suit.HEARTS),
                c(Rank.THREE, Suit.HEARTS)
        );

        assertCategory(
                HandCategory.FULL_HOUSE,
                c(Rank.QUEEN, Suit.SPADES),
                c(Rank.QUEEN, Suit.HEARTS),
                c(Rank.QUEEN, Suit.CLUBS),
                c(Rank.FOUR, Suit.DIAMONDS),
                c(Rank.FOUR, Suit.SPADES)
        );

        assertCategory(
                HandCategory.FOUR_OF_A_KIND,
                c(Rank.NINE, Suit.SPADES),
                c(Rank.NINE, Suit.HEARTS),
                c(Rank.NINE, Suit.CLUBS),
                c(Rank.NINE, Suit.DIAMONDS),
                c(Rank.ACE, Suit.SPADES)
        );

        assertCategory(
                HandCategory.STRAIGHT_FLUSH,
                c(Rank.FIVE, Suit.SPADES),
                c(Rank.SIX, Suit.SPADES),
                c(Rank.SEVEN, Suit.SPADES),
                c(Rank.EIGHT, Suit.SPADES),
                c(Rank.NINE, Suit.SPADES)
        );
    }

    // =====================================================
    // CRITERION 2: HANDLE A-2-3-4-5 STRAIGHT
    // =====================================================

    @Test
    void shouldRecognizeAceAsLowCardInStraight() {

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
    void shouldRecognizeRoyalFlushAsHighestStraightFlush() {

        HandValue result = evaluator.evaluate(List.of(
                c(Rank.TEN, Suit.SPADES),
                c(Rank.JACK, Suit.SPADES),
                c(Rank.QUEEN, Suit.SPADES),
                c(Rank.KING, Suit.SPADES),
                c(Rank.ACE, Suit.SPADES)
        ));

        assertEquals(HandCategory.STRAIGHT_FLUSH, result.category());
        assertEquals(List.of(14), result.kickers());
    }

    // =====================================================
    // CRITERION 3: SELECT BEST FIVE CARDS FROM SEVEN
    // =====================================================

    @Test
    void shouldSelectBestFiveCardsFromSevenWhenTwoTripsExist() {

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
    void shouldSelectBestFiveCardsForFlushFromSevenCards() {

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

        assertEquals(
                List.of(14, 13, 9, 7, 5),
                result.kickers()
        );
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

    // =====================================================
    // CRITERION 4: COMPARE HANDS OF SAME CATEGORY
    // =====================================================

    @Test
    void shouldComparePairUsingKickers() {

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
    void shouldCompareTwoPairsUsingHighestPairFirst() {

        HandValue playerA = new HandValue(
                HandCategory.TWO_PAIR,
                List.of(14, 10, 5)
        );

        HandValue playerB = new HandValue(
                HandCategory.TWO_PAIR,
                List.of(13, 12, 11)
        );

        assertTrue(playerA.compareTo(playerB) > 0);
    }

    @Test
    void shouldRecognizeExactTieBetweenHands() {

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
    void shouldCompareDifferentHandCategories() {

        HandValue pair = new HandValue(
                HandCategory.ONE_PAIR,
                List.of(14, 13, 12, 11)
        );

        HandValue highCard = new HandValue(
                HandCategory.HIGH_CARD,
                List.of(14, 13, 12, 11, 9)
        );

        assertTrue(pair.compareTo(highCard) > 0);
    }

    // =====================================================
    // CRITERION 5: REJECT INVALID CARDS
    // =====================================================

    @Test
    void shouldRejectDuplicateCards() {

        Card duplicate = c(Rank.ACE, Suit.SPADES);

        assertThrows(
                IllegalArgumentException.class,
                () -> evaluator.evaluate(List.of(
                        duplicate,
                        duplicate,
                        c(Rank.KING, Suit.HEARTS),
                        c(Rank.QUEEN, Suit.CLUBS),
                        c(Rank.JACK, Suit.DIAMONDS)
                ))
        );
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
    void shouldRejectNullCardList() {

        assertThrows(
                NullPointerException.class,
                () -> evaluator.evaluate(null)
        );
    }

    @Test
    void shouldRejectNullCardInsideList() {

        assertThrows(
                IllegalArgumentException.class,
                () -> evaluator.evaluate(java.util.Arrays.asList(
                        c(Rank.ACE, Suit.SPADES),
                        null,
                        c(Rank.QUEEN, Suit.CLUBS),
                        c(Rank.JACK, Suit.DIAMONDS),
                        c(Rank.TEN, Suit.SPADES)
                ))
        );
    }

    // =====================================================
    // HELPERS
    // =====================================================

    private void assertCategory(
            HandCategory expected,
            Card... cards
    ) {
        HandValue result = evaluator.evaluate(List.of(cards));

        assertEquals(expected, result.category());
    }

    private Card c(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }
}
