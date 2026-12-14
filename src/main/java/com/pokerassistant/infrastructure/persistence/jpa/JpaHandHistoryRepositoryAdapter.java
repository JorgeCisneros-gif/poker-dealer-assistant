
package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.application.port.out.HandHistoryRepository;
import com.pokerassistant.domain.history.HandHistory;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class JpaHandHistoryRepositoryAdapter
        implements HandHistoryRepository {

    private final HandHistoryJpaRepository jpaRepository;
    private final HandHistoryMapper mapper;

    public JpaHandHistoryRepositoryAdapter(
            HandHistoryJpaRepository jpaRepository,
            HandHistoryMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public HandHistory save(HandHistory history) {

        HandHistoryEntity entity = mapper.toEntity(history);

        HandHistoryEntity savedEntity = jpaRepository.save(entity);

        return mapper.toDomain(savedEntity);
    }

    @Override
    public Optional<HandHistory> findByGameIdAndHandNumber(
            UUID gameId,
            long handNumber
    ) {
        return jpaRepository
                .findByGameIdAndHandNumber(gameId, handNumber)
                .map(mapper::toDomain);
    }

    @Override
    public List<HandHistory> findAllByGameId(UUID gameId) {

        return jpaRepository
                .findAllByGameIdOrderByHandNumberDesc(gameId)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }
}
