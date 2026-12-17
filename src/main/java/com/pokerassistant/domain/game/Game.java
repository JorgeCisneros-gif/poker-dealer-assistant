
package com.pokerassistant.domain.game;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.player.PlayerParticipation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class Game {

    public enum Stage {
        PRE_FLOP,
        FLOP,
        TURN,
        RIVER,
        SHOWDOWN,
        COMPLETED
    }

    private final UUID id;
    private final long handNumber;

    private Stage stage;
    private final List<PlayerParticipation> participants;
    private final List<Card> communityCards;

    public Game(long handNumber) {
        this(UUID.randomUUID(), handNumber);
    }

    public Game(UUID id, long handNumber) {
        this.id = Objects.requireNonNull(
                id,
                "Game ID cannot be null"
        );

        if (handNumber <= 0) {
            throw new IllegalArgumentException(
                    "Hand number must be greater than zero"
            );
        }

        this.handNumber = handNumber;
        this.stage = Stage.PRE_FLOP;
        this.participants = new ArrayList<>();
        this.communityCards = new ArrayList<>();
    }

    public static Game reconstitute(
            UUID id, long handNumber, Stage stage,
            List<Card> communityCards,
            List<PlayerParticipation> participants
    ) {
        Objects.requireNonNull(stage, "Game stage cannot be null");
        Objects.requireNonNull(communityCards, "Community cards cannot be null");
        Objects.requireNonNull(participants, "Participants cannot be null");

        Game game = new Game(id, handNumber);
        for (PlayerParticipation participant : participants) {
            game.addParticipant(participant);
        }

        int cardCount = communityCards.size();
        boolean validCount = switch (stage) {
            case PRE_FLOP -> cardCount == 0;
            case FLOP -> cardCount == 3;
            case TURN -> cardCount == 4;
            case RIVER, SHOWDOWN -> cardCount == 5;
            case COMPLETED -> cardCount == 0 || cardCount == 3
                    || cardCount == 4 || cardCount == 5;
        };
        if (!validCount) {
            throw new IllegalArgumentException(
                    "Community card count does not match game stage " + stage
            );
        }

        game.validateNewCards(communityCards);
        game.communityCards.addAll(communityCards);
        game.stage = stage;
        return game;
    }

    public UUID getId() {
        return id;
    }

    public long getHandNumber() {
        return handNumber;
    }

    public Stage getStage() {
        return stage;
    }

    public List<PlayerParticipation> getParticipants() {
        return List.copyOf(participants);
    }

    public List<Card> getCommunityCards() {
        return List.copyOf(communityCards);
    }

    public void addParticipant(PlayerParticipation participation) {
        requireStage(Stage.PRE_FLOP);

        Objects.requireNonNull(
                participation,
                "Participation cannot be null"
        );

        boolean duplicatePlayer = participants.stream()
                .anyMatch(existing ->
                        existing.getPlayer().getId()
                                .equals(participation.getPlayer().getId())
                );

        if (duplicatePlayer) {
            throw new IllegalArgumentException(
                    "Player already participates in this game"
            );
        }

        boolean duplicateSeat = participants.stream()
                .anyMatch(existing ->
                        existing.getSeatNumber()
                                == participation.getSeatNumber()
                );

        if (duplicateSeat) {
            throw new IllegalArgumentException(
                    "Seat is already assigned in this game"
            );
        }

        participants.add(participation);
    }

    public void dealFlop(Card first, Card second, Card third) {
        requireStage(Stage.PRE_FLOP);
        requireMultipleActivePlayers();

        validateNewCards(List.of(first, second, third));

        communityCards.add(first);
        communityCards.add(second);
        communityCards.add(third);

        stage = Stage.FLOP;
    }

    public void dealTurn(Card card) {
        requireStage(Stage.FLOP);
        validateNewCards(List.of(card));

        communityCards.add(card);
        stage = Stage.TURN;
    }

    public void dealRiver(Card card) {
        requireStage(Stage.TURN);
        validateNewCards(List.of(card));

        communityCards.add(card);
        stage = Stage.RIVER;
    }

    public void beginShowdown() {
        requireStage(Stage.RIVER);
        stage = Stage.SHOWDOWN;
    }

    public void completeShowdown() {
        requireStage(Stage.SHOWDOWN);
        stage = Stage.COMPLETED;
    }

    public void completeByFold() {
        if (stage == Stage.COMPLETED || stage == Stage.SHOWDOWN) {
            throw new IllegalStateException(
                    "Game cannot be completed by fold in this stage"
            );
        }

        long remainingPlayers = participants.stream()
                .filter(participation -> !participation.hasFolded())
                .count();

        if (remainingPlayers != 1) {
            throw new IllegalStateException(
                    "Exactly one player must remain to complete by fold"
            );
        }

        stage = Stage.COMPLETED;
    }

    private void requireStage(Stage expected) {
        if (stage != expected) {
            throw new IllegalStateException(
                    "Expected stage " + expected + " but current stage is " + stage
            );
        }
    }

    private void requireMultipleActivePlayers() {
        long remainingPlayers = participants.stream()
                .filter(participation -> !participation.hasFolded())
                .count();

        if (remainingPlayers < 2) {
            throw new IllegalStateException(
                    "At least two players must remain in the hand"
            );
        }
    }

    private void validateNewCards(List<Card> cards) {
        Set<Card> uniqueCards = new HashSet<>();

        for (Card card : cards) {
            Objects.requireNonNull(
                    card,
                    "Community card cannot be null"
            );

            if (communityCards.contains(card) || !uniqueCards.add(card)) {
                throw new IllegalArgumentException(
                        "Duplicate card in community cards: " + card
                );
            }
        }
    }
}
