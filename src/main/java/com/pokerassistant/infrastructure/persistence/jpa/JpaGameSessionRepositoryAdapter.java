package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.application.port.out.GameSessionRepository;
import com.pokerassistant.domain.game.GameSession;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class JpaGameSessionRepositoryAdapter implements GameSessionRepository {
    private final GameSessionJpaRepository repository;
    private final GameSessionMapper mapper;

    public JpaGameSessionRepositoryAdapter(GameSessionJpaRepository repository,
            GameSessionMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public GameSession save(GameSession session) {
        GameSessionEntity candidate = mapper.toEntity(session);
        GameSessionEntity entity = repository.findById(session.getId())
                .map(existing -> {
                    existing.replaceStateFrom(candidate);
                    return existing;
                })
                .orElse(candidate);
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public Optional<GameSession> findById(UUID sessionId) {
        return repository.findById(sessionId).map(mapper::toDomain);
    }
}
