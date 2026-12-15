package com.pokerassistant.application.port.out;

import com.pokerassistant.domain.game.GameSession;

import java.util.Optional;
import java.util.UUID;

public interface GameSessionRepository {
    GameSession save(GameSession session);
    Optional<GameSession> findById(UUID sessionId);
}
