
package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.application.port.out.HandHistoryRepository;
import com.pokerassistant.domain.history.HandHistory;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class JpaHandHistorySaveIntegrationTest {

    @Autowired
    private HandHistoryRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistAndRecoverHandHistory() {

        UUID gameId = UUID.randomUUID();

        HandHistory history =
                HandHistoryIntegrationTestData.createHistory(
                        gameId,
                        1
                );

        repository.save(history);

        entityManager.flush();
        entityManager.clear();

        HandHistory restored = repository
                .findByGameIdAndHandNumber(gameId, 1)
                .orElseThrow();

        assertThat(restored.getGameId()).isEqualTo(gameId);
        assertThat(restored.getHandNumber()).isEqualTo(1);
        assertThat(restored.getEvents()).hasSize(1);

        assertThat(restored.getEvents().get(0).type())
                .isEqualTo(
                        com.pokerassistant.domain.history.HandEventType.HAND_STARTED
                );

        assertThat(restored.getEvents().get(0).sequence())
                .isEqualTo(1);
    }
}
