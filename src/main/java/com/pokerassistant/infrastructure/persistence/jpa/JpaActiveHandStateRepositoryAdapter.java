package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.application.hand.HandStateSnapshot;
import com.pokerassistant.application.port.out.ActiveHandStateRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class JpaActiveHandStateRepositoryAdapter implements ActiveHandStateRepository {
    private static final int CURRENT_SCHEMA_VERSION = 2;
    private final ActiveHandStateJpaRepository repository;
    private final ObjectMapper objectMapper;

    public JpaActiveHandStateRepositoryAdapter(ActiveHandStateJpaRepository repository,
            ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void save(UUID sessionId, HandStateSnapshot snapshot) {
        JsonNode json = objectMapper.valueToTree(snapshot);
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
            int schemaVersion = entity.getSchemaVersion();
            if (schemaVersion < 1 || schemaVersion > CURRENT_SCHEMA_VERSION) {
                throw new IllegalStateException("Unsupported active hand snapshot schema version: "
                        + schemaVersion);
            }
            // Version 1 snapshots were written only at hand startup. Their
            // missing engine fields can therefore be reconstructed as an
            // untouched pre-flop round by HandSessionRestorer.
            return objectMapper.treeToValue(entity.getStateJson(), HandStateSnapshot.class);
        });
    }

    @Override
    @Transactional
    public void deleteByGameId(UUID gameId) {
        repository.deleteById(gameId);
    }
}
