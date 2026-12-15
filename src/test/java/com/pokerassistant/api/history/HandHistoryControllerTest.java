
package com.pokerassistant.api.history;

import com.pokerassistant.application.hand.HandHistoryPersistenceService;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.history.HandEventType;
import com.pokerassistant.domain.history.HandHistory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HandHistoryControllerTest {

    private HandHistoryPersistenceService historyService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        historyService = mock(HandHistoryPersistenceService.class);

        HandHistoryController controller =
                new HandHistoryController(historyService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    @Test
    void shouldReturnHandHistory() throws Exception {

        UUID gameId = UUID.randomUUID();

        HandHistory history = createHistory(gameId, 1);

        when(historyService.find(gameId, 1))
                .thenReturn(Optional.of(history));

        mockMvc.perform(
                        get("/api/v1/games/{gameId}/hands/{handNumber}/history",
                                gameId, 1)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(gameId.toString()))
                .andExpect(jsonPath("$.handNumber").value(1))
                .andExpect(jsonPath("$.lastSequence").value(1))
                .andExpect(jsonPath("$.events.length()").value(1))
                .andExpect(jsonPath("$.events[0].sequence").value(1))
                .andExpect(jsonPath("$.events[0].type")
                        .value("HAND_STARTED"));
    }

    @Test
    void shouldReturnNotFoundWhenHistoryDoesNotExist()
            throws Exception {

        UUID gameId = UUID.randomUUID();

        when(historyService.find(gameId, 1))
                .thenReturn(Optional.empty());

        mockMvc.perform(
                        get("/api/v1/games/{gameId}/hands/{handNumber}/history",
                                gameId, 1)
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnAllHistoriesForGame() throws Exception {

        UUID gameId = UUID.randomUUID();

        HandHistory first = createHistory(gameId, 1);
        HandHistory second = createHistory(gameId, 2);

        when(historyService.findAll(gameId))
                .thenReturn(List.of(first, second));

        mockMvc.perform(
                        get("/api/v1/games/{gameId}/hands/history", gameId)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].handNumber").value(1))
                .andExpect(jsonPath("$[1].handNumber").value(2));
    }

    @Test
    void shouldReturnEmptyListWhenGameHasNoHistories()
            throws Exception {

        UUID gameId = UUID.randomUUID();

        when(historyService.findAll(gameId))
                .thenReturn(List.of());

        mockMvc.perform(
                        get("/api/v1/games/{gameId}/hands/history", gameId)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private HandHistory createHistory(UUID gameId, long handNumber) {

        HandHistory history = new HandHistory(gameId, handNumber);

        history.append(
                Instant.parse("2026-12-14T12:00:00Z"),
                HandEventType.HAND_STARTED,
                Game.Stage.PRE_FLOP,
                null,
                null,
                0,
                List.of(),
                Map.of("source", "integration-test")
        );

        return history;
    }
}
