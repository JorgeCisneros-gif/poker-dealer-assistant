package com.pokerassistant.api.hand;

import com.pokerassistant.application.hand.ActiveHandApplicationService;
import com.pokerassistant.domain.betting.BettingAction;
import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ActiveHandControllerTest {

    private final ActiveHandApplicationService service =
            mock(ActiveHandApplicationService.class);

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ActiveHandController(service))
                .build();
    }

    @Test
    void shouldExposeCheckAction() throws Exception {
        UUID sessionId = UUID.randomUUID();
        when(service.applyBettingActionForSession(
                eq(sessionId), eq(1), eq(BettingAction.CHECK), eq(0L)
        )).thenReturn(null);

        mockMvc.perform(post("/api/v1/sessions/{sessionId}/hands/actions/check", sessionId)
                        .contentType("application/json")
                        .content("""
                                {"seatNumber": 1, "amount": 0}
                                """))
                .andExpect(status().isOk());

        verify(service).applyBettingActionForSession(
                sessionId, 1, BettingAction.CHECK, 0L
        );
    }

    @Test
    void shouldExposeBetActionAndForwardAmount() throws Exception {
        UUID sessionId = UUID.randomUUID();
        when(service.applyBettingActionForSession(
                eq(sessionId), eq(2), eq(BettingAction.BET), eq(100L)
        )).thenReturn(null);

        mockMvc.perform(post("/api/v1/sessions/{sessionId}/hands/actions/bet", sessionId)
                        .contentType("application/json")
                        .content("""
                                {"seatNumber": 2, "amount": 100}
                                """))
                .andExpect(status().isOk());

        verify(service).applyBettingActionForSession(
                sessionId, 2, BettingAction.BET, 100L
        );
    }

    @Test
    void shouldExposeCommunityCardProgression() throws Exception {
        UUID sessionId = UUID.randomUUID();
        when(service.advanceForSession(eq(sessionId), eq(List.of(
                new Card(Rank.TWO, Suit.CLUBS),
                new Card(Rank.THREE, Suit.DIAMONDS),
                new Card(Rank.FOUR, Suit.HEARTS)
        )))).thenReturn(null);

        mockMvc.perform(post("/api/v1/sessions/{sessionId}/hands/advance", sessionId)
                        .contentType("application/json")
                        .content("""
                                {
                                  "communityCards": [
                                    {"rank": "TWO", "suit": "CLUBS"},
                                    {"rank": "THREE", "suit": "DIAMONDS"},
                                    {"rank": "FOUR", "suit": "HEARTS"}
                                  ]
                                }
                                """))
                .andExpect(status().isOk());

        verify(service).advanceForSession(sessionId, List.of(
                new Card(Rank.TWO, Suit.CLUBS),
                new Card(Rank.THREE, Suit.DIAMONDS),
                new Card(Rank.FOUR, Suit.HEARTS)
        ));
    }

    @Test
    void shouldExposeShowdownSettlement() throws Exception {
        UUID sessionId = UUID.randomUUID();
        Map<Integer, List<Card>> cards = Map.of(
                1, List.of(new Card(Rank.ACE, Suit.SPADES),
                        new Card(Rank.ACE, Suit.HEARTS))
        );
        when(service.settleShowdownForSession(eq(sessionId), eq(cards))).thenReturn(null);

        mockMvc.perform(post("/api/v1/sessions/{sessionId}/hands/showdown", sessionId)
                        .contentType("application/json")
                        .content("""
                                {
                                  "revealedHoleCards": {
                                    "1": [
                                      {"rank": "ACE", "suit": "SPADES"},
                                      {"rank": "ACE", "suit": "HEARTS"}
                                    ]
                                  }
                                }
                                """))
                .andExpect(status().isOk());

        verify(service).settleShowdownForSession(sessionId, cards);
    }

    @Test
    void shouldTranslateIllegalStateIntoConflict() throws Exception {
        UUID sessionId = UUID.randomUUID();
        when(service.applyBettingActionForSession(
                eq(sessionId), eq(1), eq(BettingAction.CHECK), eq(0L)
        )).thenThrow(new IllegalStateException("It is not this player's turn"));

        mockMvc.perform(post("/api/v1/sessions/{sessionId}/hands/actions/check", sessionId)
                        .contentType("application/json")
                        .content("""
                                {"seatNumber": 1, "amount": 0}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldAllowEmptyCommunityCardListWhenEnteringShowdown() throws Exception {
        UUID sessionId = UUID.randomUUID();
        when(service.advanceForSession(eq(sessionId), eq(List.of()))).thenReturn(null);

        mockMvc.perform(post("/api/v1/sessions/{sessionId}/hands/advance", sessionId)
                        .contentType("application/json")
                        .content("""
                                {"communityCards": []}
                                """))
                .andExpect(status().isOk());

        verify(service).advanceForSession(sessionId, List.of());
    }
}
