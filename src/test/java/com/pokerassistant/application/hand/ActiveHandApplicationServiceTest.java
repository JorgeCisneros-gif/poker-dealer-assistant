
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.game.Game;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ActiveHandApplicationServiceTest {

    private ActiveHandSessionRegistry registry;
    private ActiveHandApplicationService service;

    @BeforeEach
    void setUp() {
        registry = new ActiveHandSessionRegistry();
        service = new ActiveHandApplicationService(registry);
    }

    @Test
    void shouldStartHandAndRegisterActiveSession() {

        StartHandCommand command = createCommand();

        HandStateSnapshot snapshot = service.startHand(command);

        assertNotNull(snapshot);
        assertNotNull(snapshot.gameId());

        assertEquals(1, snapshot.handNumber());
        assertEquals(Game.Stage.PRE_FLOP, snapshot.stage());
        assertEquals(1, snapshot.dealerButtonSeatNumber());

        assertEquals(2, snapshot.players().size());

        assertTrue(
                registry.find(snapshot.gameId()).isPresent()
        );

        assertEquals(1, registry.size());
    }

    @Test
    void shouldGeneratePlayerIdsWhenTheyAreNotProvided() {

        HandStateSnapshot snapshot = service.startHand(createCommand());

        assertNotNull(snapshot.players().get(0).playerId());
        assertNotNull(snapshot.players().get(1).playerId());

        assertNotEquals(
                snapshot.players().get(0).playerId(),
                snapshot.players().get(1).playerId()
        );
    }

    @Test
    void shouldRejectStartingHandWithInvalidPlayerSeat() {

        StartHandCommand command = new StartHandCommand(
                1,
                6,
                1,
                List.of(
                        new StartHandCommand.PlayerAtSeat(
                                UUID.randomUUID(),
                                "Player 1",
                                1,
                                1000
                        ),
                        new StartHandCommand.PlayerAtSeat(
                                UUID.randomUUID(),
                                "Player 2",
                                7,
                                1000
                        )
                ),
                10,
                20,
                0,
                BettingRound.BettingStructure.NO_LIMIT,
                20
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.startHand(command)
        );

        assertEquals(0, registry.size());
    }

    @Test
    void shouldRemoveRegisteredSession() {

        HandStateSnapshot snapshot = service.startHand(createCommand());

        assertTrue(registry.remove(snapshot.gameId()));
        assertFalse(registry.find(snapshot.gameId()).isPresent());
        assertEquals(0, registry.size());
    }

    private StartHandCommand createCommand() {

        return new StartHandCommand(
                1,
                6,
                1,
                List.of(
                        new StartHandCommand.PlayerAtSeat(
                                UUID.randomUUID(),
                                "Player 1",
                                1,
                                1000
                        ),
                        new StartHandCommand.PlayerAtSeat(
                                UUID.randomUUID(),
                                "Player 2",
                                2,
                                1000
                        )
                ),
                10,
                20,
                0,
                BettingRound.BettingStructure.NO_LIMIT,
                20
        );
    }
}
