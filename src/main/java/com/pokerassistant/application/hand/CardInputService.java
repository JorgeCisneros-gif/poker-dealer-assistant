
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class CardInputService {

    private final CardValidation validation;
    private final CommunityCardService communityCardService;

    private final Map<Integer, List<Card>> revealedHoleCards =
            new HashMap<>();

    public CardInputService() {
        this(
                new CardValidation(),
                new CommunityCardService()
        );
    }

    public CardInputService(
            CardValidation validation,
            CommunityCardService communityCardService
    ) {
        this.validation = Objects.requireNonNull(validation);
        this.communityCardService =
                Objects.requireNonNull(communityCardService);
    }

    public void registerHoleCards(
            Game game,
            int seatNumber,
            List<Card> cards
    ) {
        Objects.requireNonNull(game, "Game cannot be null");

        if (seatNumber <= 0) {
            throw new IllegalArgumentException(
                    "Seat number must be greater than zero"
            );
        }

        if (game.getStage() != Game.Stage.SHOWDOWN
                && game.getStage() != Game.Stage.COMPLETED) {
            throw new IllegalStateException(
                    "Hole cards can only be registered when revealed"
            );
        }

        boolean participantExists = game.getParticipants()
                .stream()
                .anyMatch(participant ->
                        participant.getSeatNumber() == seatNumber
                );

        if (!participantExists) {
            throw new IllegalArgumentException(
                    "Unknown participant seat: " + seatNumber
            );
        }

        if (revealedHoleCards.containsKey(seatNumber)) {
            throw new IllegalStateException(
                    "Hole cards already registered for seat " + seatNumber
            );
        }

        validation.validateHoleCards(cards);

        List<Card> allRegisteredCards = new ArrayList<>(
                game.getCommunityCards()
        );

        revealedHoleCards.values().forEach(
                allRegisteredCards::addAll
        );

        validation.validateNoDuplicatesAcross(
                allRegisteredCards,
                cards
        );

        revealedHoleCards.put(
                seatNumber,
                List.copyOf(cards)
        );
    }

    public void registerFlop(Game game, List<Card> cards) {
        Objects.requireNonNull(game);

        if (game.getCommunityCards().size() != 0) {
            throw new IllegalStateException("Flop already started");
        }

        validation.validateCommunityCards(cards);

        communityCardService.dealFlop(game, cards);
    }

    public void registerTurn(Game game, Card card) {
        Objects.requireNonNull(game);

        List<Card> allCards = new ArrayList<>(
                game.getCommunityCards()
        );

        allCards.add(card);
        validation.validateCommunityCards(allCards);

        communityCardService.dealTurn(game, card);
    }

    public void registerRiver(Game game, Card card) {
        Objects.requireNonNull(game);

        List<Card> allCards = new ArrayList<>(
                game.getCommunityCards()
        );

        allCards.add(card);
        validation.validateCommunityCards(allCards);

        communityCardService.dealRiver(game, card);
    }

    public Map<Integer, List<Card>> getRevealedHoleCards() {
        Map<Integer, List<Card>> result = new HashMap<>();

        revealedHoleCards.forEach((seat, cards) ->
                result.put(seat, List.copyOf(cards))
        );

        return Map.copyOf(result);
    }

    public List<Card> getHoleCards(int seatNumber) {
        List<Card> cards = revealedHoleCards.get(seatNumber);

        return cards == null ? List.of() : List.copyOf(cards);
    }

    public void clear() {
        revealedHoleCards.clear();
    }
}
