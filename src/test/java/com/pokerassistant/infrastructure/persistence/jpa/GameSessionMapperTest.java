package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.application.session.CreateGameSessionCommand;
import com.pokerassistant.application.session.GameSessionApplicationService;
import com.pokerassistant.application.session.GameSessionRegistry;
import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.game.GameSession;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GameSessionMapperTest {
    @Test
    void shouldPreserveSessionTablePlayersStacksAndConfigurationOnRoundTrip() {
        GameSessionApplicationService service =
                new GameSessionApplicationService(new GameSessionRegistry());
        GameSession original = service.create(new CreateGameSessionCommand(
                6, 1,
                List.of(
                        new CreateGameSessionCommand.PlayerData(UUID.randomUUID(), "Player 1", 1, 1500),
                        new CreateGameSessionCommand.PlayerData(UUID.randomUUID(), "Player 2", 4, 750)
                ),
                25, 50, 0, BettingRound.BettingStructure.NO_LIMIT, 50
        ));

        GameSessionMapper mapper = new GameSessionMapper();
        GameSession restored = mapper.toDomain(mapper.toEntity(original));

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getTable().getId(), restored.getTable().getId());
        assertEquals(original.getStatus(), restored.getStatus());
        assertEquals(original.getTable().getCapacity(), restored.getTable().getCapacity());
        assertEquals(original.getTable().getDealerButtonSeatNumber(),
                restored.getTable().getDealerButtonSeatNumber());
        assertEquals(original.getBlindStructure().getSmallBlind(),
                restored.getBlindStructure().getSmallBlind());
        assertEquals(original.getBlindStructure().getBigBlind(),
                restored.getBlindStructure().getBigBlind());
        assertEquals(original.getBettingStructure(), restored.getBettingStructure());
        assertEquals(original.getMinimumBet(), restored.getMinimumBet());
        assertEquals(original.getTable().getOccupiedSeatCount(),
                restored.getTable().getOccupiedSeatCount());
        assertEquals(original.getTable().getSeat(1).getPlayer().getId(),
                restored.getTable().getSeat(1).getPlayer().getId());
        assertEquals(1500, restored.getTable().getSeat(1).getStack());
        assertEquals(750, restored.getTable().getSeat(4).getStack());
    }
}
