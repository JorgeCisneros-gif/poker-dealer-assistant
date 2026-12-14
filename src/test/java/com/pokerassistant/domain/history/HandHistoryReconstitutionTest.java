
package com.pokerassistant.domain.history;

import com.pokerassistant.domain.game.Game;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HandHistoryReconstitutionTest {

    private final UUID gameId = UUID.randomUUID();

    private final Instant occurredAt =
            Instant.parse("2026-12-14T12:00:00Z");

    @Test
    void shouldRestoreHistoryAndPreserveEventIdentifiers() {

        HandEvent first = event(1);
        HandEvent second = event(2);

        HandHistory history = HandHistory.reconstitute(
                gameId,
                1,
                List.of(first, second)
        );

        assertThat(history.getGameId()).isEqualTo(gameId);
        assertThat(history.getHandNumber()).isEqualTo(1);
        assertThat(history.getLastSequence()).isEqualTo(2);
        assertThat(history.getEvents())
                .containsExactly(first, second);
    }

    @Test
    void shouldContinueSequenceAfterReconstitution() {

        HandHistory history = HandHistory.reconstitute(
                gameId,
                1,
                List.of(event(1), event(2))
        );

        HandEvent next = history.append(
                occurredAt,
                HandEventType.PLAYER_CALLED,
                Game.Stage.PRE_FLOP,
                2,
                "CALL",
                50,
                List.of(),
                Map.of()
        );

        assertThat(next.sequence()).isEqualTo(3);
        assertThat(history.getLastSequence()).isEqualTo(3);
    }

    @Test
    void shouldRejectEventsFromAnotherGame() {

        HandEvent invalidEvent = new HandEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                1,
                1,
                occurredAt,
                HandEventType.HAND_STARTED,
                Game.Stage.PRE_FLOP,
                null,
                null,
                0,
                List.of(),
                Map.of()
        );

        assertThatThrownBy(() ->
                HandHistory.reconstitute(
                        gameId,
                        1,
                        List.of(invalidEvent)
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectEventsFromAnotherHand() {

        HandEvent invalidEvent = new HandEvent(
                UUID.randomUUID(),
                gameId,
                2,
                1,
                occurredAt,
                HandEventType.HAND_STARTED,
                Game.Stage.PRE_FLOP,
                null,
                null,
                0,
                List.of(),
                Map.of()
        );

        assertThatThrownBy(() ->
                HandHistory.reconstitute(
                        gameId,
                        1,
                        List.of(invalidEvent)
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNonSequentialEvents() {

        assertThatThrownBy(() ->
                HandHistory.reconstitute(
                        gameId,
                        1,
                        List.of(event(2))
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldNotAdvanceSequenceWhenEventCreationFails() {

        HandHistory history = new HandHistory(gameId, 1);

        assertThatThrownBy(() ->
                history.append(
                        occurredAt,
                        null,
                        Game.Stage.PRE_FLOP,
                        null,
                        null,
                        0,
                        List.of(),
                        Map.of()
                )
        ).isInstanceOf(NullPointerException.class);

        assertThat(history.getLastSequence()).isZero();
        assertThat(history.isEmpty()).isTrue();
    }

    private HandEvent event(long sequence) {

        return new HandEvent(
                UUID.randomUUID(),
                gameId,
                1,
                sequence,
                occurredAt,
                HandEventType.HAND_STARTED,
                Game.Stage.PRE_FLOP,
                null,
                null,
                0,
                List.of(),
                Map.of()
        );
    }
}
