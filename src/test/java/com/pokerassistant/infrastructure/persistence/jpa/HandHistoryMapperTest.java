
package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.history.HandEvent;
import com.pokerassistant.domain.history.HandEventType;
import com.pokerassistant.domain.history.HandHistory;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class HandHistoryMapperTest {

    private final HandHistoryMapper mapper = new HandHistoryMapper();

    @Test
    void shouldMapDomainHistoryToJpaEntity() {

        HandHistory history = createHistory();

        HandHistoryEntity entity = mapper.toEntity(history);

        assertThat(entity.getGameId()).isEqualTo(history.getGameId());
        assertThat(entity.getHandNumber())
                .isEqualTo(history.getHandNumber());

        assertThat(entity.getId()).isNotNull();

        assertThat(entity.getEvents()).hasSize(1);

        HandEventEntity event = entity.getEvents().get(0);

        assertThat(event.getEventId())
                .isEqualTo(history.getEvents().get(0).eventId());

        assertThat(event.getSequence()).isEqualTo(1);
        assertThat(event.getType())
                .isEqualTo(HandEventType.HAND_STARTED);
    }

    @Test
    void shouldMapJpaEntityToDomainHistory() {

        HandHistory original = createHistory();

        HandHistoryEntity entity = mapper.toEntity(original);

        HandHistory restored = mapper.toDomain(entity);

        assertThat(restored.getGameId())
                .isEqualTo(original.getGameId());

        assertThat(restored.getHandNumber())
                .isEqualTo(original.getHandNumber());

        assertThat(restored.getEvents())
                .containsExactlyElementsOf(original.getEvents());
    }

    @Test
    void shouldPreserveEventCardsAndDetails() {

        HandHistory original = createHistory();

        HandHistoryEntity entity = mapper.toEntity(original);

        HandHistory restored = mapper.toDomain(entity);

        HandEvent restoredEvent = restored.getEvents().get(0);

        assertThat(restoredEvent.cards())
                .containsExactly(
                        new Card(Rank.ACE, Suit.SPADES),
                        new Card(Rank.KING, Suit.HEARTS)
                );

        assertThat(restoredEvent.details())
                .containsEntry("source", "manual");
    }

    @Test
    void shouldGenerateStableHistoryIdentifier() {

        HandHistory history = createHistory();

        UUID firstId = mapper.toEntity(history).getId();
        UUID secondId = mapper.toEntity(history).getId();

        assertThat(firstId).isEqualTo(secondId);
    }

    private HandHistory createHistory() {

        UUID gameId = UUID.randomUUID();

        HandHistory history = new HandHistory(gameId, 1);

        history.append(
                Instant.parse("2026-12-14T12:00:00Z"),
                HandEventType.HAND_STARTED,
                Game.Stage.PRE_FLOP,
                null,
                null,
                0,
                List.of(
                        new Card(Rank.ACE, Suit.SPADES),
                        new Card(Rank.KING, Suit.HEARTS)
                ),
                Map.of("source", "manual")
        );

        return history;
    }
}
