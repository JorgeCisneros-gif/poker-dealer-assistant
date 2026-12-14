
package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.application.port.out.HandHistoryRepository;
import com.pokerassistant.domain.history.HandHistory;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class JpaHandHistoryQueryIntegrationTest {

    @Autowired
    private HandHistoryRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldReturnGameHistoriesOrderedByHandNumberDescending() {

        UUID gameId = UUID.randomUUID();

        repository.save(
                HandHistoryIntegrationTestData.createHistory(gameId, 1)
        );

        repository.save(
                HandHistoryIntegrationTestData.createHistory(gameId, 2)
        );

        repository.save(
                HandHistoryIntegrationTestData.createHistory(gameId, 3)
        );

        entityManager.flush();
        entityManager.clear();

        List<HandHistory> histories =
                repository.findAllByGameId(gameId);

        assertThat(histories)
                .extracting(HandHistory::getHandNumber)
                .containsExactly(3L, 2L, 1L);
    }

    @Test
    void shouldReturnEmptyListWhenGameHasNoHistory() {

        List<HandHistory> histories =
                repository.findAllByGameId(UUID.randomUUID());

        assertThat(histories).isEmpty();
    }
}
