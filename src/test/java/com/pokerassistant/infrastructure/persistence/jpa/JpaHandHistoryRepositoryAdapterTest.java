
package com.pokerassistant.application.hand;

import com.pokerassistant.application.port.out.HandHistoryRepository;
import com.pokerassistant.domain.history.HandHistory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HandHistoryPersistenceServiceTest {

    private FakeHandHistoryRepository repository;
    private HandHistoryPersistenceService service;

    @BeforeEach
    void setUp() {
        repository = new FakeHandHistoryRepository();
        service = new HandHistoryPersistenceService(repository);
    }

    @Test
    void shouldSaveHistory() {

        HandHistory history = new HandHistory(UUID.randomUUID(), 1);

        HandHistory saved = service.save(history);

        assertThat(saved).isSameAs(history);
        assertThat(repository.savedHistory).isSameAs(history);
    }

    @Test
    void shouldFindHistory() {

        HandHistory history = new HandHistory(UUID.randomUUID(), 1);
        repository.save(history);

        Optional<HandHistory> result =
                service.find(history.getGameId(), 1);

        assertThat(result).contains(history);
    }

    @Test
    void shouldReturnAllHistories() {

        UUID gameId = UUID.randomUUID();

        HandHistory first = new HandHistory(gameId, 1);
        HandHistory second = new HandHistory(gameId, 2);

        repository.save(first);
        repository.save(second);

        List<HandHistory> result = service.findAll(gameId);

        assertThat(result).containsExactly(first, second);
    }

    @Test
    void shouldRejectNullGameId() {

        assertThatThrownBy(() -> service.findAll(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectInvalidHandNumber() {

        assertThatThrownBy(() ->
                service.find(UUID.randomUUID(), 0)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    private static class FakeHandHistoryRepository
            implements HandHistoryRepository {

        private final List<HandHistory> histories = new ArrayList<>();

        private HandHistory savedHistory;

        @Override
        public HandHistory save(HandHistory history) {
            savedHistory = history;

            histories.removeIf(existing ->
                    existing.getGameId().equals(history.getGameId())
                            && existing.getHandNumber() == history.getHandNumber()
            );

            histories.add(history);
            return history;
        }

        @Override
        public Optional<HandHistory> findByGameIdAndHandNumber(
                UUID gameId,
                long handNumber
        ) {
            return histories.stream()
                    .filter(history -> history.getGameId().equals(gameId))
                    .filter(history -> history.getHandNumber() == handNumber)
                    .findFirst();
        }

        @Override
        public List<HandHistory> findAllByGameId(UUID gameId) {
            return histories.stream()
                    .filter(history -> history.getGameId().equals(gameId))
                    .toList();
        }
    }
}
