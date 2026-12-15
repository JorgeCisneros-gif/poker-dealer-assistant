package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.application.port.out.GameSessionRepository;
import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.game.GameSession;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.table.PokerTable;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class JpaGameSessionPersistenceIntegrationTest {
    @Autowired
    private GameSessionRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistAndReconstituteSessionTablePlayersAndStacks() {
        UUID sessionId = UUID.randomUUID();
        UUID tableId = UUID.randomUUID();
        UUID playerOneId = UUID.randomUUID();
        UUID playerTwoId = UUID.randomUUID();

        PokerTable table = new PokerTable(tableId, 6);
        table.seatPlayer(1, new Player(playerOneId, "Player 1"), 1200);
        table.seatPlayer(4, new Player(playerTwoId, "Player 2"), 800);
        table.setDealerButton(4);

        GameSession session = new GameSession(
                sessionId, table, new BlindStructure(25, 50, 0),
                BettingRound.BettingStructure.NO_LIMIT, 50
        );

        repository.save(session);
        entityManager.flush();
        entityManager.clear();

        GameSession restored = repository.findById(sessionId).orElseThrow();

        assertThat(restored.getId()).isEqualTo(sessionId);
        assertThat(restored.getTable().getId()).isEqualTo(tableId);
        assertThat(restored.getTable().getCapacity()).isEqualTo(6);
        assertThat(restored.getTable().getDealerButtonSeatNumber()).isEqualTo(4);
        assertThat(restored.getCurrentHandNumber()).isZero();
        assertThat(restored.getCurrentHandId()).isNull();
        assertThat(restored.getBlindStructure().getSmallBlind()).isEqualTo(25);
        assertThat(restored.getBlindStructure().getBigBlind()).isEqualTo(50);
        assertThat(restored.getBettingStructure()).isEqualTo(BettingRound.BettingStructure.NO_LIMIT);
        assertThat(restored.getTable().getOccupiedSeatCount()).isEqualTo(2);
        assertThat(restored.getTable().getSeat(1).getPlayer().getId()).isEqualTo(playerOneId);
        assertThat(restored.getTable().getSeat(1).getStack()).isEqualTo(1200);
        assertThat(restored.getTable().getSeat(4).getPlayer().getId()).isEqualTo(playerTwoId);
        assertThat(restored.getTable().getSeat(4).getStack()).isEqualTo(800);
    }

    @Test
    void shouldUpdatePersistedStacksWithoutReplacingSessionIdentity() {
        UUID sessionId = UUID.randomUUID();
        PokerTable table = new PokerTable(UUID.randomUUID(), 2);
        table.seatPlayer(1, new Player("Player 1"), 1000);
        table.seatPlayer(2, new Player("Player 2"), 1000);
        table.setDealerButton(1);
        GameSession session = new GameSession(
                sessionId, table, new BlindStructure(10, 20, 0),
                BettingRound.BettingStructure.NO_LIMIT, 20
        );

        repository.save(session);
        entityManager.flush();
        table.getSeat(1).removeChips(150);
        repository.save(session);
        entityManager.flush();
        entityManager.clear();

        GameSession restored = repository.findById(sessionId).orElseThrow();
        assertThat(restored.getId()).isEqualTo(sessionId);
        assertThat(restored.getTable().getSeat(1).getStack()).isEqualTo(850);
        assertThat(restored.getTable().getSeat(2).getStack()).isEqualTo(1000);
    }
}
