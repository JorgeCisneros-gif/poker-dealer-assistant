
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

class CardValidationTest {

    private final CardValidation validation = new CardValidation();

    @Test
    void shouldAcceptTwoDifferentHoleCards() {
        assertThatCode(() ->
                validation.validateHoleCards(List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.KING, Suit.SPADES)
                ))
        ).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectHoleCardsWithWrongSize() {
        assertThatThrownBy(() ->
                validation.validateHoleCards(List.of(
                        card(Rank.ACE, Suit.SPADES)
                ))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectDuplicateHoleCards() {
        Card ace = card(Rank.ACE, Suit.SPADES);

        assertThatThrownBy(() ->
                validation.validateHoleCards(List.of(ace, ace))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectDuplicateCommunityCards() {
        Card ace = card(Rank.ACE, Suit.SPADES);

        assertThatThrownBy(() ->
                validation.validateCommunityCards(List.of(
                        ace,
                        ace
                ))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectMoreThanFiveCommunityCards() {
        assertThatThrownBy(() ->
                validation.validateCommunityCards(List.of(
                        card(Rank.TWO, Suit.HEARTS),
                        card(Rank.THREE, Suit.HEARTS),
                        card(Rank.FOUR, Suit.HEARTS),
                        card(Rank.FIVE, Suit.HEARTS),
                        card(Rank.SIX, Suit.HEARTS),
                        card(Rank.SEVEN, Suit.HEARTS)
                ))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectDuplicateAcrossTwoLists() {
        Card ace = card(Rank.ACE, Suit.SPADES);

        assertThatThrownBy(() ->
                validation.validateNoDuplicatesAcross(
                        List.of(ace),
                        List.of(ace)
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    private Card card(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }
}
