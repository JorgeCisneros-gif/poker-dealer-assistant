package com.pokerassistant.application.hand;

import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.history.HandEvent;
import com.pokerassistant.domain.history.HandEventType;
import com.pokerassistant.domain.history.HandHistory;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HandHistoryServiceTest {

    private final Instant fixedInstant =
            Instant.parse("2026-12-14T12:00:00Z");

    private final HandHistoryService service =
            new HandHistoryService(
                    Clock.fixed(fixedInstant, ZoneOffset.UTC)
            );

    @Test
    void shouldCreateHistoryFromGame() {
        Game game = new Game(1);

        HandHistory history = service.create(game);

        assertThat(history.getGameId()).isEqualTo(game.getId());
        assertThat(history.getHandNumber()).isEqualTo(1);
        assertThat(history.isEmpty()).isTrue();
        assertThat(history.getLastSequence()).isZero();
    }

    @Test
    void shouldRecordEventWithCorrectInformation() {
        Game game = new Game(1);
        HandHistory history = service.create(game);

        HandEvent event = service.record(
                history,
                HandEventType.HAND_STARTED,
                game
        );

        assertThat(event.gameId()).isEqualTo(game.getId());
        assertThat(event.handNumber()).isEqualTo(1);
        assertThat(event.sequence()).isEqualTo(1);
        assertThat(event.type()).isEqualTo(
                HandEventType.HAND_STARTED
        );
        assertThat(event.stage()).isEqualTo(Game.Stage.PRE_FLOP);
        assertThat(event.occurredAt()).isEqualTo(fixedInstant);
    }

    @Test
    void shouldMaintainSequentialEventNumbers() {
        Game game = new Game(1);
        HandHistory history = service.create(game);

        HandEvent first = service.record(
                history,
                HandEventType.HAND_STARTED,
                game
        );

        HandEvent second = service.record(
                history,
                HandEventType.BETTING_ROUND_COMPLETED,
                game
        );

        HandEvent third = service.record(
                history,
                HandEventType.STREET_ADVANCED,
                game
        );

        assertThat(first.sequence()).isEqualTo(1);
        assertThat(second.sequence()).isEqualTo(2);
        assertThat(third.sequence()).isEqualTo(3);

        assertThat(history.getLastSequence()).isEqualTo(3);
    }

    @Test
    void shouldKeepEventsInInsertionOrder() {
        Game game = new Game(1);
        HandHistory history = service.create(game);

        service.record(
                history,
                HandEventType.HAND_STARTED,
                game
        );

        service.record(
                history,
                HandEventType.SHOWDOWN_STARTED,
                game
        );

        assertThat(history.getEvents())
                .extracting(HandEvent::type)
                .containsExactly(
                        HandEventType.HAND_STARTED,
                        HandEventType.SHOWDOWN_STARTED
                );
    }

    @Test
    void shouldReturnImmutableEventCollection() {
        Game game = new Game(1);
        HandHistory history = service.create(game);

        service.record(
                history,
                HandEventType.HAND_STARTED,
                game
        );

        assertThatThrownBy(
                () -> history.getEvents().clear()
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldPreserveEventDetails() {
        Game game = new Game(1);
        HandHistory history = service.create(game);

        HandEvent event = service.record(
                history,
                HandEventType.PLAYER_RAISED,
                game.getStage(),
                2,
                "RAISE",
                100,
                null,
                Map.of("reason", "player action")
        );

        assertThat(event.seatNumber()).isEqualTo(2);
        assertThat(event.action()).isEqualTo("RAISE");
        assertThat(event.amount()).isEqualTo(100);
        assertThat(event.details())
                .containsEntry("reason", "player action");
    }

    @Test
    void shouldRejectInvalidHandNumber() {
        assertThatThrownBy(
                () -> new HandHistory(gameId(), 0)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    private java.util.UUID gameId() {
        return java.util.UUID.randomUUID();
    }
}