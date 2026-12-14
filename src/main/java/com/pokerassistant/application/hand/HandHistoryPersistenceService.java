
package com.pokerassistant.application.hand;

import com.pokerassistant.application.port.out.HandHistoryRepository;
import com.pokerassistant.domain.history.HandHistory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class HandHistoryPersistenceService {

    private final HandHistoryRepository repository;

    public HandHistoryPersistenceService(
            HandHistoryRepository repository
    ) {
        this.repository = Objects.requireNonNull(
                repository,
                "Repository cannot be null"
        );
    }

    @Transactional
    public HandHistory save(HandHistory history) {

        Objects.requireNonNull(
                history,
                "Hand history cannot be null"
        );

        return repository.save(history);
    }

    @Transactional(readOnly = true)
    public Optional<HandHistory> find(
            UUID gameId,
            long handNumber
    ) {
        Objects.requireNonNull(gameId, "Game ID cannot be null");

        if (handNumber <= 0) {
            throw new IllegalArgumentException(
                    "Hand number must be greater than zero"
            );
        }

        return repository.findByGameIdAndHandNumber(
                gameId,
                handNumber
        );
    }

    @Transactional(readOnly = true)
    public List<HandHistory> findAll(UUID gameId) {

        Objects.requireNonNull(gameId, "Game ID cannot be null");

        return repository.findAllByGameId(gameId);
    }
}
