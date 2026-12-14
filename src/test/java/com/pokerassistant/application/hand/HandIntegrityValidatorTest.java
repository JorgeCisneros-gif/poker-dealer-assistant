
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.pot.Pot;
import com.pokerassistant.domain.pot.PotManager;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

class HandIntegrityValidatorTest {

    private final HandIntegrityValidator validator =
            new HandIntegrityValidator();

    @Test
    void shouldValidateConsistentShowdown() {
        Game game = createShowdownGame();

        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(1, 2)
        );

        assertThatCode(() ->
                validator.validateForShowdown(
                        game,
                        Map.of(1, 100L, 2, 100L),
                        calculation(pot)
                )
        ).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectShowdownWhenGameIsNotInShowdownStage() {
        Game game = createGame();

        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(1, 2)
        );

        assertThatThrownBy(() ->
                validator.validateForShowdown(
                        game,
                        Map.of(1, 100L, 2, 100L),
                        calculation(pot)
                )
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SHOWDOWN");
    }

    @Test
    void shouldRejectShowdownWithOnlyOneRemainingPlayer() {
        Game game = createGame();

        game.dealFlop(
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.HEARTS),
                card(Rank.FOUR, Suit.HEARTS)
        );

        game.dealTurn(card(Rank.FIVE, Suit.HEARTS));
        game.dealRiver(card(Rank.SIX, Suit.HEARTS));

        game.getParticipants().get(1).fold();
        game.beginShowdown();

        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(1)
        );

        assertThatThrownBy(() ->
                validator.validateForShowdown(
                        game,
                        Map.of(1, 100L, 2, 100L),
                        calculation(pot)
                )
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("At least two players");
    }

    @Test
    void shouldValidateConsistentFoldSettlement() {
        Game game = createFoldedGame();

        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(1)
        );

        assertThatCode(() ->
                validator.validateForFold(
                        game,
                        Map.of(1, 100L, 2, 100L),
                        calculation(pot)
                )
        ).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectFoldSettlementWithMultipleRemainingPlayers() {
        Game game = createShowdownGame();
        game.completeShowdown();

        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(1, 2)
        );

        assertThatThrownBy(() ->
                validator.validateForFold(
                        game,
                        Map.of(1, 100L, 2, 100L),
                        calculation(pot)
                )
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Exactly one player");
    }

    @Test
    void shouldRejectContributionAndPotAmountMismatch() {
        Game game = createFoldedGame();

        Pot pot = new Pot(
                1,
                150,
                Set.of(1, 2),
                Set.of(1)
        );

        assertThatThrownBy(() ->
                validator.validateForFold(
                        game,
                        Map.of(1, 100L, 2, 100L),
                        calculation(pot)
                )
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Chip conservation violation");
    }

    @Test
    void shouldRejectContributionFromUnknownSeat() {
        Game game = createFoldedGame();

        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(1)
        );

        assertThatThrownBy(() ->
                validator.validateForFold(
                        game,
                        Map.of(
                                1, 100L,
                                2, 100L,
                                3, 50L
                        ),
                        calculation(pot)
                )
        ).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unknown seat");
    }

    @Test
    void shouldRejectFoldedPlayerAsEligibleForPot() {
        Game game = createFoldedGame();

        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(1, 2)
        );

        assertThatThrownBy(() ->
                validator.validateForFold(
                        game,
                        Map.of(1, 100L, 2, 100L),
                        calculation(pot)
                )
        ).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("folded player");
    }

    @Test
    void shouldIncludeRefundsWhenValidatingChipConservation() {
        Game game = createFoldedGame();

        Pot pot = new Pot(
                1,
                200,
                Set.of(1, 2),
                Set.of(1)
        );

        PotManager.PotCalculation calculation =
                new PotManager.PotCalculation(
                        List.of(pot),
                        Map.of(2, 50L)
                );

        assertThatCode(() ->
                validator.validateForFold(
                        game,
                        Map.of(1, 200L, 2, 50L),
                        calculation
                )
        ).doesNotThrowAnyException();
    }

    private Game createGame() {
        Game game = new Game(1);

        game.addParticipant(
                new PlayerParticipation(new Player("Player 1"), 1)
        );

        game.addParticipant(
                new PlayerParticipation(new Player("Player 2"), 2)
        );

        return game;
    }

    private Game createShowdownGame() {
        Game game = createGame();

        game.dealFlop(
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.DIAMONDS),
                card(Rank.FOUR, Suit.CLUBS)
        );

        game.dealTurn(card(Rank.FIVE, Suit.SPADES));
        game.dealRiver(card(Rank.SIX, Suit.HEARTS));
        game.beginShowdown();

        return game;
    }

    private Game createFoldedGame() {
        Game game = createGame();

        game.getParticipants().get(1).fold();
        game.completeByFold();

        return game;
    }

    private PotManager.PotCalculation calculation(Pot pot) {
        return new PotManager.PotCalculation(
                List.of(pot),
                Map.of()
        );
    }

    private Card card(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }
}
