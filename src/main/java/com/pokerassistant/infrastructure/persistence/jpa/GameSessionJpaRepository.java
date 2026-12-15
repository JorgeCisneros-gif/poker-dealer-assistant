package com.pokerassistant.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GameSessionJpaRepository extends JpaRepository<GameSessionEntity, UUID> {
    @Override
    @EntityGraph(attributePaths = "players")
    Optional<GameSessionEntity> findById(UUID id);
}
