
package com.pokerassistant.domain.game;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.player.PlayerParticipation;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GameTest {

    private PlayerParticipation participation(String name, int seat) {
        return new PlayerParticipation(new Player(name), seat);
    }

    private Card card(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }

    private Game createGameWithTwoPlayers() {
        Game game = new Game(1);
        game.addParticipant(participation("Jorge", 1));
        game.addParticipant(participation("Carlos", 2));
        return game;
    }

    @Test
    void shouldCreateGameInPreFlopStage() {
        Game game = new Game(1);

        assertThat(game.getId()).isNotNull();
        assertThat(game.getHandNumber()).isEqualTo(1);
        assertThat(game.getStage()).isEqualTo(Game.Stage.PRE_FLOP);
        assertThat(game.getParticipants()).isEmpty();
        assertThat(game.getCommunityCards()).isEmpty();
    }

    @Test
    void shouldRejectInvalidHandNumber() {
        assertThatThrownBy(() -> new Game(0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new Game(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullGameId() {
        assertThatThrownBy(() -> new Game(null, 1))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldCreateGameWithProvidedId() {
        UUID id = UUID.randomUUID();

        Game game = new Game(id, 5);

        assertThat(game.getId()).isEqualTo(id);
        assertThat(game.getHandNumber()).isEqualTo(5);
    }

    @Test
    void shouldAddParticipants() {
        Game game = createGameWithTwoPlayers();

        assertThat(game.getParticipants()).hasSize(2);
    }

    @Test
    void shouldRejectNullParticipation() {
        Game game = new Game(1);

        assertThatThrownBy(() -> game.addParticipant(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectDuplicatePlayer() {
        Game game = new Game(1);
        Player player = new Player("Jorge");

        game.addParticipant(new PlayerParticipation(player, 1));

        assertThatThrownBy(() ->
                game.addParticipant(new PlayerParticipation(player, 2))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectDuplicateSeat() {
        Game game = new Game(1);

        game.addParticipant(participation("Jorge", 1));

        assertThatThrownBy(() ->
                game.addParticipant(participation("Carlos", 1))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectFlopWithLessThanTwoRemainingPlayers() {
        Game game = new Game(1);

        PlayerParticipation player = participation("Jorge", 1);
        game.addParticipant(player);
        player.fold();

        assertThatThrownBy(() ->
                game.dealFlop(
                        card(Rank.ACE, Suit.SPADES),
                        card(Rank.KING, Suit.HEARTS),
                        card(Rank.QUEEN, Suit.DIAMONDS)
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldDealFlop() {
        Game game = createGameWithTwoPlayers();

        game.dealFlop(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.QUEEN, Suit.DIAMONDS)
        );

        assertThat(game.getStage()).isEqualTo(Game.Stage.FLOP);
        assertThat(game.getCommunityCards()).hasSize(3);
    }

    @Test
    void shouldRejectDuplicateCardsInFlop() {
        Game game = createGameWithTwoPlayers();

        Card duplicate = card(Rank.ACE, Suit.SPADES);

        assertThatThrownBy(() ->
                game.dealFlop(
                        duplicate,
                        duplicate,
                        card(Rank.QUEEN, Suit.DIAMONDS)
                )
        ).isInstanceOf(IllegalArgumentException.class);

        assertThat(game.getStage()).isEqualTo(Game.Stage.PRE_FLOP);
        assertThat(game.getCommunityCards()).isEmpty();
    }

    @Test
    void shouldRejectCardAlreadyOnBoard() {
        Game game = createGameWithTwoPlayers();

        Card ace = card(Rank.ACE, Suit.SPADES);

        game.dealFlop(
                ace,
                card(Rank.KING, Suit.HEARTS),
                card(Rank.QUEEN, Suit.DIAMONDS)
        );

        assertThatThrownBy(() -> game.dealTurn(ace))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(game.getStage()).isEqualTo(Game.Stage.FLOP);
        assertThat(game.getCommunityCards()).hasSize(3);
    }

    @Test
    void shouldRejectTurnBeforeFlop() {
        Game game = createGameWithTwoPlayers();

        assertThatThrownBy(() ->
                game.dealTurn(card(Rank.TWO, Suit.CLUBS))
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldDealTurnAndRiverInCorrectOrder() {
        Game game = createGameWithTwoPlayers();

        game.dealFlop(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.QUEEN, Suit.DIAMONDS)
        );

        game.dealTurn(card(Rank.JACK, Suit.CLUBS));

        assertThat(game.getStage()).isEqualTo(Game.Stage.TURN);
        assertThat(game.getCommunityCards()).hasSize(4);

        game.dealRiver(card(Rank.TEN, Suit.SPADES));

        assertThat(game.getStage()).isEqualTo(Game.Stage.RIVER);
        assertThat(game.getCommunityCards()).hasSize(5);
    }

    @Test
    void shouldRejectShowdownBeforeRiver() {
        Game game = createGameWithTwoPlayers();

        assertThatThrownBy(game::beginShowdown)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldCompleteShowdown() {
        Game game = createGameWithTwoPlayers();

        game.dealFlop(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.QUEEN, Suit.DIAMONDS)
        );

        game.dealTurn(card(Rank.JACK, Suit.CLUBS));
        game.dealRiver(card(Rank.TEN, Suit.SPADES));

        game.beginShowdown();

        assertThat(game.getStage()).isEqualTo(Game.Stage.SHOWDOWN);

        game.completeShowdown();

        assertThat(game.getStage()).isEqualTo(Game.Stage.COMPLETED);
    }

    @Test
    void shouldCompleteGameWhenAllButOnePlayerFold() {
        Game game = createGameWithTwoPlayers();

        game.getParticipants().get(0).fold();

        game.completeByFold();

        assertThat(game.getStage()).isEqualTo(Game.Stage.COMPLETED);
    }

    @Test
    void shouldRejectCompletionByFoldWhenMultiplePlayersRemain() {
        Game game = createGameWithTwoPlayers();

        assertThatThrownBy(game::completeByFold)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRejectAddingParticipantAfterPreFlop() {
        Game game = createGameWithTwoPlayers();

        game.dealFlop(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.QUEEN, Suit.DIAMONDS)
        );

        assertThatThrownBy(() ->
                game.addParticipant(participation("Pedro", 3))
        ).isInstanceOf(IllegalStateException.class);
    }
}
