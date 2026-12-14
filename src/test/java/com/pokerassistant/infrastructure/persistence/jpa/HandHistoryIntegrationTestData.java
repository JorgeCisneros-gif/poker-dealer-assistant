
package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.history.HandEventType;
import com.pokerassistant.domain.history.HandHistory;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class HandHistoryIntegrationTestData {

    private HandHistoryIntegrationTestData() {
    }

    static HandHistory createHistory(UUID gameId, long handNumber) {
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

    static HandHistory createHistoryWithCommunityCards(
            UUID gameId,
            long handNumber
    ) {
        HandHistory history = createHistory(gameId, handNumber);

        history.append(
                Instant.parse("2026-12-14T12:01:00Z"),
                HandEventType.COMMUNITY_CARDS_DEALT,
                Game.Stage.FLOP,
                null,
                "FLOP",
                0,
                List.of(
                        new Card(Rank.ACE, Suit.SPADES),
                        new Card(Rank.KING, Suit.HEARTS),
                        new Card(Rank.QUEEN, Suit.DIAMONDS)
                ),
                Map.of(
                        "source", "manual",
                        "street", "flop"
                )
        );

        return history;
    }
}
