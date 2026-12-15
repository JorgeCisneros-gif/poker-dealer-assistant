
package com.pokerassistant.api.history;

import com.pokerassistant.domain.history.HandHistory;

import java.util.List;
import java.util.UUID;

public record HandHistoryResponse(
        UUID gameId,
        long handNumber,
        long lastSequence,
        List<HandEventResponse> events
) {

    public HandHistoryResponse {
        events = List.copyOf(events);
    }

    public static HandHistoryResponse from(HandHistory history) {
        List<HandEventResponse> events = history.getEvents()
                .stream()
                .map(HandEventResponse::from)
                .toList();

        return new HandHistoryResponse(
                history.getGameId(),
                history.getHandNumber(),
                history.getLastSequence(),
                events
        );
    }
}
