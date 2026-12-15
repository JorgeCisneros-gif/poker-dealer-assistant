package com.pokerassistant.application.session;

import com.pokerassistant.domain.game.GameSession;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class GameSessionRegistry {

    private final ConcurrentMap<UUID, GameSession> sessions = new ConcurrentHashMap<>();

    public void register(GameSession session) {
        Objects.requireNonNull(session, "Game session cannot be null");
        GameSession previous = sessions.putIfAbsent(session.getId(), session);
        if (previous != null) {
            throw new IllegalStateException("Game session already exists: " + session.getId());
        }
    }

    public Optional<GameSession> find(UUID sessionId) {
        Objects.requireNonNull(sessionId, "Session ID cannot be null");
        return Optional.ofNullable(sessions.get(sessionId));
    }

    public int size() {
        return sessions.size();
    }
}
