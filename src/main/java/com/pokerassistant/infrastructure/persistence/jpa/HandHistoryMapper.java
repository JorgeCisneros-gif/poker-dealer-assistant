
package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.domain.history.HandEvent;
import com.pokerassistant.domain.history.HandHistory;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Component
public class HandHistoryMapper {

    public HandHistoryEntity toEntity(HandHistory history) {

        UUID historyId = UUID.nameUUIDFromBytes(
                (history.getGameId() + ":" + history.getHandNumber())
                        .getBytes(StandardCharsets.UTF_8)
        );

        HandHistoryEntity entity = new HandHistoryEntity(
                historyId,
                history.getGameId(),
                history.getHandNumber()
        );

        for (HandEvent event : history.getEvents()) {

            HandEventEntity eventEntity = new HandEventEntity(
                    event.eventId(),
                    event.sequence(),
                    event.occurredAt(),
                    event.type(),
                    event.stage(),
                    event.seatNumber(),
                    event.action(),
                    event.amount(),
                    event.cards(),
                    event.details()
            );

            entity.addEvent(eventEntity);
        }

        return entity;
    }

    public HandHistory toDomain(HandHistoryEntity entity) {

        List<HandEvent> events = entity.getEvents()
                .stream()
                .map(event -> new HandEvent(
                        event.getEventId(),
                        entity.getGameId(),
                        entity.getHandNumber(),
                        event.getSequence(),
                        event.getOccurredAt(),
                        event.getType(),
                        event.getStage(),
                        event.getSeatNumber(),
                        event.getAction(),
                        event.getAmount(),
                        event.getCards(),
                        event.getDetails()
                ))
                .toList();

        return HandHistory.reconstitute(
                entity.getGameId(),
                entity.getHandNumber(),
                events
        );
    }
}
