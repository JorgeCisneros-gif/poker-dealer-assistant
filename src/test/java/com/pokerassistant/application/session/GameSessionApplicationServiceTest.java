package com.pokerassistant.application.session;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.game.GameSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GameSessionApplicationServiceTest {

    private GameSessionRegistry registry;
    private GameSessionApplicationService service;

    @BeforeEach
    void setUp() {
        registry = new GameSessionRegistry();
        service = new GameSessionApplicationService(registry);
    }

    @Test
    void shouldCreateAndRegisterGameSessionWithPlayersAndStacks() {
        GameSession session = service.create(validCommand());

        assertNotNull(session.getId());
        assertEquals(GameSession.Status.ACTIVE, session.getStatus());
        assertEquals(0, session.getCurrentHandNumber());
        assertEquals(6, session.getTable().getCapacity());
        assertEquals(1, session.getTable().getDealerButtonSeatNumber());
        assertEquals(3, session.getTable().getOccupiedSeatCount());
        assertEquals(10, session.getBlindStructure().getSmallBlind());
        assertEquals(20, session.getBlindStructure().getBigBlind());
        assertEquals(20, session.getMinimumBet());

        assertEquals(1000, session.getTable().getSeat(1).getStack());
        assertEquals(1000, session.getTable().getSeat(3).getStack());
        assertEquals(1000, session.getTable().getSeat(5).getStack());
        assertSame(session, registry.find(session.getId()).orElseThrow());
        assertEquals(1, registry.size());
    }

    @Test
    void shouldRejectSessionWithFewerThanTwoPlayers() {
        assertThrows(IllegalArgumentException.class, () ->
                new CreateGameSessionCommand(
                        6, 1,
                        List.of(new CreateGameSessionCommand.PlayerData(
                                null, "P1", 1, 1000)),
                        10, 20, 0,
                        BettingRound.BettingStructure.NO_LIMIT, 20
                )
        );

        assertEquals(0, registry.size());
    }

    @Test
    void shouldRejectDuplicateSeatAndKeepRegistryUnchanged() {
        CreateGameSessionCommand command = new CreateGameSessionCommand(
                6, 1,
                List.of(
                        new CreateGameSessionCommand.PlayerData(null, "P1", 1, 1000),
                        new CreateGameSessionCommand.PlayerData(null, "P2", 1, 1000)
                ),
                10, 20, 0,
                BettingRound.BettingStructure.NO_LIMIT, 20
        );

        assertThrows(IllegalStateException.class, () -> service.create(command));
        assertEquals(0, registry.size());
    }

    private CreateGameSessionCommand validCommand() {
        return new CreateGameSessionCommand(
                6,
                1,
                List.of(
                        new CreateGameSessionCommand.PlayerData(UUID.randomUUID(), "P1", 1, 1000),
                        new CreateGameSessionCommand.PlayerData(UUID.randomUUID(), "P2", 3, 1000),
                        new CreateGameSessionCommand.PlayerData(UUID.randomUUID(), "P3", 5, 1000)
                ),
                10,
                20,
                0,
                BettingRound.BettingStructure.NO_LIMIT,
                20
        );
    }
}
