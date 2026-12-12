
package com.pokerassistant.domain.card;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DeckTest {

    @Test
    void shouldCreateDeckWith52Cards() {
        Deck deck = new Deck();

        assertEquals(52, deck.remainingCards());
        assertFalse(deck.isEmpty());
    }

    @Test
    void shouldContain52UniqueCards() {
        Deck deck = new Deck();
        Set<Card> cards = new HashSet<>();

        for (int i = 0; i < 52; i++) {
            cards.add(deck.draw());
        }

        assertEquals(52, cards.size());
        assertTrue(deck.isEmpty());
    }

    @Test
    void shouldDecreaseRemainingCardsAfterDraw() {
        Deck deck = new Deck();

        Card card = deck.draw();

        assertNotNull(card);
        assertEquals(51, deck.remainingCards());
    }

    @Test
    void shouldNotAllowDrawingFromEmptyDeck() {
        Deck deck = new Deck();

        for (int i = 0; i < 52; i++) {
            deck.draw();
        }

        assertThrows(
                IllegalStateException.class,
                deck::draw
        );
    }
}
