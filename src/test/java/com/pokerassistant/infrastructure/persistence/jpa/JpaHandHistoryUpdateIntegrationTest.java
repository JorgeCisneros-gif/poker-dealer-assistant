
package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.application.port.out.HandHistoryRepository;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.history.HandEventType;
import com.pokerassistant.domain.history.HandHistory;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class JpaHandHistoryUpdateIntegrationTest {

    @Autowired
    private HandHistoryRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldAppendEventsWhenSavingExistingHistory() {

        UUID gameId = UUID.randomUUID();

        HandHistory history =
                HandHistoryIntegrationTestData.createHistory(
                        gameId,
                        1
                );

        repository.save(history);

        history.append(
                Instant.parse("2026-12-14T12:02:00Z"),
                HandEventType.PLAYER_CALLED,
                Game.Stage.PRE_FLOP,
                2,
                "CALL",
                100,
                List.of(),
                Map.of("source", "manual")
        );

        repository.save(history);

        entityManager.flush();
        entityManager.clear();

        HandHistory restored = repository
                .findByGameIdAndHandNumber(gameId, 1)
                .orElseThrow();

        assertThat(restored.getEvents()).hasSize(2);

        assertThat(restored.getEvents())
                .extracting(event -> event.sequence())
                .containsExactly(1L, 2L);

        assertThat(restored.getEvents())
                .extracting(event -> event.type())
                .containsExactly(
                        HandEventType.HAND_STARTED,
                        HandEventType.PLAYER_CALLED
                );
    }
}
