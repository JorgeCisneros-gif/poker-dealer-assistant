package com.pokerassistant.domain.card;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class CardTest {
    @Test
    void shouldCreateCardCorrectly() {

        Card card = new Card(Rank.ACE, Suit.SPADES);

        assertEquals(Rank.ACE, card.rank());
        assertEquals(Suit.SPADES, card.suit());
        assertEquals(14, card.rank().getValue());
    }

    @Test
    void shouldNotAllowNullRank() {

        assertThrows(
                NullPointerException.class,
                () -> new Card(null, Suit.HEARTS)
        );
    }

    @Test
    void shouldNotAllowNullSuit() {

        assertThrows(
                NullPointerException.class,
                () -> new Card(Rank.KING, null)
        );
    }

    @Test
    void shouldRecognizeDifferentCards() {

        Card first = new Card(Rank.ACE, Suit.SPADES);
        Card second = new Card(Rank.ACE, Suit.HEARTS);

        assertNotEquals(first, second);
    }
}
