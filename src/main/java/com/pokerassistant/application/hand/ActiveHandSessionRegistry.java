
package com.pokerassistant.application.hand;

import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class ActiveHandSessionRegistry {

    private final ConcurrentMap<UUID, HandLifecycleService.HandSession>
            sessions = new ConcurrentHashMap<>();

    public void register(HandLifecycleService.HandSession session) {
        Objects.requireNonNull(session, "Hand session cannot be null");

        UUID gameId = session.game().getId();

        HandLifecycleService.HandSession previous =
                sessions.putIfAbsent(gameId, session);

        if (previous != null) {
            throw new IllegalStateException(
                    "An active hand already exists for game: " + gameId
            );
        }
    }

    public Optional<HandLifecycleService.HandSession> find(UUID gameId) {
        Objects.requireNonNull(gameId, "Game ID cannot be null");
        return Optional.ofNullable(sessions.get(gameId));
    }

    public boolean remove(UUID gameId) {
        Objects.requireNonNull(gameId, "Game ID cannot be null");
        return sessions.remove(gameId) != null;
    }

    public int size() {
        return sessions.size();
    }
}
