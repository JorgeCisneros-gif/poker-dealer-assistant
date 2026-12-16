package com.pokerassistant.application.hand;

import com.pokerassistant.application.port.out.GameSessionRepository;
import com.pokerassistant.application.session.CreateGameSessionCommand;
import com.pokerassistant.application.session.GameSessionApplicationService;
import com.pokerassistant.application.session.GameSessionRegistry;
import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.game.GameSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class ActiveHandApplicationServiceTest {

    private ActiveHandSessionRegistry registry;
    private ActiveHandApplicationService service;

    @BeforeEach
    void setUp() {
        registry = new ActiveHandSessionRegistry();
        service = new ActiveHandApplicationService(
                registry,
                new HandLifecycleService(),
                new HandStateSnapshotService()
        );
    }

    @Test
    void shouldStartHandAndRegisterActiveSession() {
        HandStateSnapshot snapshot = service.startHand(createCommand());

        assertNotNull(snapshot);
        assertNotNull(snapshot.gameId());
        assertEquals(1, snapshot.handNumber());
        assertEquals(Game.Stage.PRE_FLOP, snapshot.stage());
        assertEquals(1, snapshot.dealerButtonSeatNumber());
        assertEquals(2, snapshot.players().size());
        assertTrue(registry.find(snapshot.gameId()).isPresent());
        assertEquals(1, registry.size());
    }

    @Test
    void shouldGeneratePlayerIdsWhenTheyAreNotProvided() {
        HandStateSnapshot snapshot = service.startHand(createCommand());

        assertNotNull(snapshot.players().get(0).playerId());
        assertNotNull(snapshot.players().get(1).playerId());
        assertNotEquals(snapshot.players().get(0).playerId(),
                snapshot.players().get(1).playerId());
    }

    @Test
    void shouldRejectStartingHandWithInvalidPlayerSeat() {
        StartHandCommand command = new StartHandCommand(
                1, 6, 1,
                List.of(
                        new StartHandCommand.PlayerAtSeat(UUID.randomUUID(), "Player 1", 1, 1000),
                        new StartHandCommand.PlayerAtSeat(UUID.randomUUID(), "Player 2", 7, 1000)),
                10, 20, 0, BettingRound.BettingStructure.NO_LIMIT, 20);

        assertThrows(IllegalArgumentException.class, () -> service.startHand(command));
        assertEquals(0, registry.size());
    }

    @Test
    void shouldRemoveRegisteredSession() {
        HandStateSnapshot snapshot = service.startHand(createCommand());

        assertTrue(registry.remove(snapshot.gameId()));
        assertFalse(registry.find(snapshot.gameId()).isPresent());
        assertEquals(0, registry.size());
    }

    @Test
    void shouldStartHandFromPersistedSessionAndPreserveTableAndPlayerIdentity() {
        InMemoryGameSessionRepository repository = new InMemoryGameSessionRepository();
        GameSessionApplicationService gameSessions =
                new GameSessionApplicationService(new GameSessionRegistry(), repository);
        GameSession created = gameSessions.create(new CreateGameSessionCommand(
                6, 1,
                List.of(
                        new CreateGameSessionCommand.PlayerData(null, "Jugador 1", 1, 10000),
                        new CreateGameSessionCommand.PlayerData(null, "Jugador 2", 2, 10000),
                        new CreateGameSessionCommand.PlayerData(null, "Jugador 3", 3, 10000)),
                50, 100, 0, BettingRound.BettingStructure.NO_LIMIT, 100));

        UUID sessionId = created.getId();
        UUID tableId = created.getTable().getId();
        Map<Integer, UUID> playerIds = Map.of(
                1, created.getTable().getSeat(1).getPlayer().getId(),
                2, created.getTable().getSeat(2).getPlayer().getId(),
                3, created.getTable().getSeat(3).getPlayer().getId());

        ActiveHandApplicationService persistedService =
                new ActiveHandApplicationService(
                        registry, gameSessions, new HandLifecycleService(),
                        new HandStateSnapshotService());

        HandStateSnapshot snapshot = persistedService.startHand(sessionId);

        GameSession reloaded = gameSessions.find(sessionId).orElseThrow();
        assertEquals(tableId, reloaded.getTable().getId());
        assertEquals(1, reloaded.getCurrentHandNumber());
        assertEquals(snapshot.gameId(), reloaded.getCurrentHandId());
        assertEquals(playerIds.get(1), reloaded.getTable().getSeat(1).getPlayer().getId());
        assertEquals(playerIds.get(2), reloaded.getTable().getSeat(2).getPlayer().getId());
        assertEquals(playerIds.get(3), reloaded.getTable().getSeat(3).getPlayer().getId());

        assertEquals(10000, snapshot.players().stream()
                .filter(player -> player.seatNumber() == 1).findFirst().orElseThrow().stack());
        assertEquals(9950, snapshot.players().stream()
                .filter(player -> player.seatNumber() == 2).findFirst().orElseThrow().stack());
        assertEquals(9900, snapshot.players().stream()
                .filter(player -> player.seatNumber() == 3).findFirst().orElseThrow().stack());
        assertTrue(registry.find(snapshot.gameId()).isPresent());
    }

    private StartHandCommand createCommand() {
        return new StartHandCommand(
                1, 6, 1,
                List.of(
                        new StartHandCommand.PlayerAtSeat(UUID.randomUUID(), "Player 1", 1, 1000),
                        new StartHandCommand.PlayerAtSeat(UUID.randomUUID(), "Player 2", 2, 1000)),
                10, 20, 0, BettingRound.BettingStructure.NO_LIMIT, 20);
    }

    private static class InMemoryGameSessionRepository implements GameSessionRepository {
        private final Map<UUID, GameSession> sessions = new ConcurrentHashMap<>();

        @Override
        public GameSession save(GameSession session) {
            sessions.put(session.getId(), session);
            return session;
        }

        @Override
        public Optional<GameSession> findById(UUID sessionId) {
            return Optional.ofNullable(sessions.get(sessionId));
        }
    }
}
