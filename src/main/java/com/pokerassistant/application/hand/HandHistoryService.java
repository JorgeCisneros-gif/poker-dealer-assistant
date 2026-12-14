package com.pokerassistant.application.hand;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.history.HandEvent;
import com.pokerassistant.domain.history.HandEventType;
import com.pokerassistant.domain.history.HandHistory;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class HandHistoryService {

    private final Clock clock;

    public HandHistoryService() {
        this(Clock.systemUTC());
    }

    public HandHistoryService(Clock clock) {
        this.clock = Objects.requireNonNull(
                clock,
                "Clock cannot be null"
        );
    }

    public HandHistory create(Game game) {
        Objects.requireNonNull(game, "Game cannot be null");

        return new HandHistory(
                game.getId(),
                game.getHandNumber()
        );
    }

    public HandEvent record(
            HandHistory history,
            HandEventType type,
            Game.Stage stage,
            Integer seatNumber,
            String action,
            long amount,
            List<Card> cards,
            Map<String, String> details
    ) {
        Objects.requireNonNull(history, "History cannot be null");

        return history.append(
                clock.instant(),
                type,
                stage,
                seatNumber,
                action,
                amount,
                cards,
                details
        );
    }

    public HandEvent record(
            HandHistory history,
            HandEventType type,
            Game game
    ) {
        Objects.requireNonNull(game, "Game cannot be null");

        return record(
                history,
                type,
                game.getStage(),
                null,
                null,
                0,
                List.of(),
                Map.of()
        );
    }
}