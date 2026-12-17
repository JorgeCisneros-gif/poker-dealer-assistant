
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
    private final ConcurrentMap<UUID, UUID> sessionIdsByGame =
            new ConcurrentHashMap<>();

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

    public void register(UUID sessionId, HandLifecycleService.HandSession session) {
        Objects.requireNonNull(sessionId, "Game session ID cannot be null");
        register(session);
        UUID previous = sessionIdsByGame.putIfAbsent(session.game().getId(), sessionId);
        if (previous != null && !previous.equals(sessionId)) {
            sessions.remove(session.game().getId(), session);
            throw new IllegalStateException("Hand is already associated with another game session");
        }
    }

    public Optional<UUID> findSessionId(UUID gameId) {
        Objects.requireNonNull(gameId, "Game ID cannot be null");
        return Optional.ofNullable(sessionIdsByGame.get(gameId));
    }

    public Optional<HandLifecycleService.HandSession> find(UUID gameId) {
        Objects.requireNonNull(gameId, "Game ID cannot be null");
        return Optional.ofNullable(sessions.get(gameId));
    }

    public boolean remove(UUID gameId) {
        Objects.requireNonNull(gameId, "Game ID cannot be null");
        sessionIdsByGame.remove(gameId);\n        return sessions.remove(gameId) != null;
    }

    public int size() {
        return sessions.size();
    }
}
