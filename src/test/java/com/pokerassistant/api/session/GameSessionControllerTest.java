package com.pokerassistant.api.session;

import com.pokerassistant.application.session.GameSessionApplicationService;
import com.pokerassistant.application.session.GameSessionRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

class GameSessionControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        GameSessionApplicationService service =
                new GameSessionApplicationService(new GameSessionRegistry());
        mockMvc = MockMvcBuilders
                .standaloneSetup(new GameSessionController(service))
                .build();
    }

    @Test
    void shouldCreateSessionAndReturnCreatedResponse() throws Exception {
        String request = """
                {
                  "tableCapacity": 6,
                  "dealerButtonSeatNumber": 1,
                  "players": [
                    {"playerName": "P1", "seatNumber": 1, "initialStack": 1000},
                    {"playerName": "P2", "seatNumber": 3, "initialStack": 1000},
                    {"playerName": "P3", "seatNumber": 5, "initialStack": 1000}
                  ],
                  "smallBlind": 10,
                  "bigBlind": 20,
                  "ante": 0,
                  "bettingStructure": "NO_LIMIT",
                  "minimumBet": 20
                }
                """;

        mockMvc.perform(post("/api/v1/sessions")
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sessionId").isNotEmpty())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.tableCapacity").value(6))
                .andExpect(jsonPath("$.dealerButtonSeatNumber").value(1))
                .andExpect(jsonPath("$.currentHandNumber").value(0))
                .andExpect(jsonPath("$.players.length()").value(3))
                .andExpect(jsonPath("$.players[0].stack").value(1000))
                .andExpect(jsonPath("$.smallBlind").value(10))
                .andExpect(jsonPath("$.bigBlind").value(20));
    }

    @Test
    void shouldRetrieveCreatedSession() throws Exception {
        String request = """
                {
                  "tableCapacity": 6,
                  "dealerButtonSeatNumber": 1,
                  "players": [
                    {"playerName": "P1", "seatNumber": 1, "initialStack": 1000},
                    {"playerName": "P2", "seatNumber": 3, "initialStack": 1000}
                  ],
                  "smallBlind": 10,
                  "bigBlind": 20,
                  "ante": 0,
                  "bettingStructure": "NO_LIMIT",
                  "minimumBet": 20
                }
                """;

        String response = mockMvc.perform(post("/api/v1/sessions")
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Matcher sessionIdMatcher = Pattern.compile("\\\"sessionId\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"")
                .matcher(response);
        org.junit.jupiter.api.Assertions.assertTrue(
                sessionIdMatcher.find(),
                "The response must contain sessionId"
        );
        String sessionId = sessionIdMatcher.group(1);

        mockMvc.perform(get("/api/v1/sessions/{sessionId}", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId))
                .andExpect(jsonPath("$.players.length()").value(2));
    }

    @Test
    void shouldRejectInvalidSessionRequest() throws Exception {
        String request = """
                {
                  "tableCapacity": 6,
                  "dealerButtonSeatNumber": 1,
                  "players": [
                    {"playerName": "P1", "seatNumber": 1, "initialStack": 1000}
                  ],
                  "smallBlind": 10,
                  "bigBlind": 20,
                  "ante": 0,
                  "bettingStructure": "NO_LIMIT",
                  "minimumBet": 20
                }
                """;

        mockMvc.perform(post("/api/v1/sessions")
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isBadRequest());
    }
}
