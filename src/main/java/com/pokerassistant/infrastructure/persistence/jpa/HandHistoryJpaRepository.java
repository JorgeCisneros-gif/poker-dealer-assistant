package com.pokerassistant.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HandHistoryJpaRepository
        extends JpaRepository<HandHistoryEntity, UUID> {

    @EntityGraph(attributePaths = "events")
    Optional<HandHistoryEntity> findByGameIdAndHandNumber(
            UUID gameId,
            long handNumber
    );

    List<HandHistoryEntity> findAllByGameIdOrderByHandNumberDesc(
            UUID gameId
    );
}