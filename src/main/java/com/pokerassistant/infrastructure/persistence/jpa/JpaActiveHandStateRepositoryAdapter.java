package com.pokerassistant.infrastructure.persistence.jpa;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pokerassistant.application.hand.HandStateSnapshot;
import com.pokerassistant.application.port.out.ActiveHandStateRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class JpaActiveHandStateRepositoryAdapter implements ActiveHandStateRepository {
    private static final int CURRENT_SCHEMA_VERSION = 1;
    private final ActiveHandStateJpaRepository repository;
    private final ObjectMapper objectMapper;

    public JpaActiveHandStateRepositoryAdapter(ActiveHandStateJpaRepository repository,
            ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Override @Transactional
    public void save(UUID sessionId, HandStateSnapshot snapshot) {
        final String json;
        try {
            json = objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize active hand snapshot "
                    + snapshot.gameId(), exception);
        }
        ActiveHandStateEntity entity = repository.findById(snapshot.gameId())
                .orElseGet(() -> new ActiveHandStateEntity(snapshot.gameId(), sessionId,
                        snapshot.handNumber(), snapshot.stage().name(),
                        CURRENT_SCHEMA_VERSION, json));
        if (!entity.getSessionId().equals(sessionId)) {
            throw new IllegalStateException("Active hand belongs to a different game session");
        }
        entity.replaceState(snapshot.handNumber(), snapshot.stage().name(),
                CURRENT_SCHEMA_VERSION, json);
        repository.saveAndFlush(entity);
    }

    @Override
    public Optional<HandStateSnapshot> findByGameId(UUID gameId) {
        return repository.findById(gameId).map(entity -> {
            if (entity.getSchemaVersion() != CURRENT_SCHEMA_VERSION) {
                throw new IllegalStateException("Unsupported active hand snapshot schema version: "
                        + entity.getSchemaVersion());
            }
            try {
                return objectMapper.readValue(entity.getStateJson(), HandStateSnapshot.class);
            } catch (IOException exception) {
                throw new IllegalStateException("Could not deserialize active hand snapshot "
                        + gameId, exception);
            }
        });
    }

    @Override @Transactional
    public void deleteByGameId(UUID gameId) { repository.deleteById(gameId); }
}
