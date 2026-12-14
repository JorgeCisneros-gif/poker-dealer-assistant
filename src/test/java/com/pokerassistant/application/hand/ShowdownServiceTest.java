
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.pot.Pot;
import com.pokerassistant.domain.pot.PotManager;
import com.pokerassistant.domain.result.HandResult;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

class ShowdownServiceTest {

    private final ShowdownService service =
            new ShowdownService();

    @Test
    void shouldResolveWinnerAtShowdown() {
        Game game = createShowdownGame();

        HandResult result = service.resolve(
                game,
                createPotCalculation(),
                validHoleCards(),
                1
        );

        assertThat(result.getWinnerSeatNumbers())
                .containsExactly(1);

        assertThat(result.getPayouts())
                .isEqualTo(Map.of(1, 200L));

        assertThat(result.getTotalDistributed())
                .isEqualTo(200);
    }

    @Test
    void shouldResolveTieBetweenPlayers() {
        Game game = createShowdownGame();

        Map<Integer, List<Card>> holeCards = Map.of(
                1, List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.KING, Suit.CLUBS)
                ),
                2, List.of(
                        card(Rank.ACE, Suit.HEARTS),
                        card(Rank.KING, Suit.DIAMONDS)
                )
        );

        HandResult result = service.resolve(
                game,
                createPotCalculation(),
                holeCards,
                1
        );

        assertThat(result.getWinnerSeatNumbers())
                .containsExactlyInAnyOrder(1, 2);

        assertThat(result.getPayouts())
                .isEqualTo(Map.of(
                        1, 100L,
                        2, 100L
                ));
    }

    @Test
    void shouldRejectGameOutsideShowdown() {
        Game game = new Game(1);

        assertThatThrownBy(() ->
                service.resolve(
                        game,
                        createPotCalculation(),
                        validHoleCards(),
                        1
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectMissingHoleCards() {
        Game game = createShowdownGame();

        Map<Integer, List<Card>> holeCards = Map.of(
                1, List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.ACE, Suit.CLUBS)
                )
        );

        assertThatThrownBy(() ->
                service.resolve(
                        game,
                        createPotCalculation(),
                        holeCards,
                        1
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectDuplicateCardsAcrossPlayers() {
        Game game = createShowdownGame();

        Map<Integer, List<Card>> holeCards = Map.of(
                1, List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.ACE, Suit.CLUBS)
                ),
                2, List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.KING, Suit.CLUBS)
                )
        );

        assertThatThrownBy(() ->
                service.resolve(
                        game,
                        createPotCalculation(),
                        holeCards,
                        1
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectInvalidHoleCardCount() {
        Game game = createShowdownGame();

        Map<Integer, List<Card>> holeCards = Map.of(
                1, List.of(
                        card(Rank.ACE, Suit.SPADES)
                ),
                2, List.of(
                        card(Rank.KING, Suit.SPADES),
                        card(Rank.KING, Suit.CLUBS)
                )
        );

        assertThatThrownBy(() ->
                service.resolve(
                        game,
                        createPotCalculation(),
                        holeCards,
                        1
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    private Game createShowdownGame() {
        Game game = new Game(1);

        game.addParticipant(
                new PlayerParticipation(
                        new Player("Player 1"),
                        1
                )
        );

        game.addParticipant(
                new PlayerParticipation(
                        new Player("Player 2"),
                        2
                )
        );

        game.dealFlop(
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.DIAMONDS),
                card(Rank.SEVEN, Suit.CLUBS)
        );

        game.dealTurn(
                card(Rank.NINE, Suit.SPADES)
        );

        game.dealRiver(
                card(Rank.JACK, Suit.HEARTS)
        );

        game.beginShowdown();

        return game;
    }

    private PotManager.PotCalculation createPotCalculation() {
        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(1, 2)
        );

        return new PotManager.PotCalculation(
                List.of(pot),
                Map.of()
        );
    }

    private Map<Integer, List<Card>> validHoleCards() {
        return Map.of(
                1, List.of(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.ACE, Suit.CLUBS)
                ),
                2, List.of(
                        card(Rank.KING, Suit.SPADES),
                        card(Rank.KING, Suit.CLUBS)
                )
        );
    }

    private Card card(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }
}
