
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Rank;
import com.pokerassistant.domain.card.Suit;
import com.pokerassistant.domain.evaluator.HandEvaluator;
import com.pokerassistant.domain.pot.Pot;
import com.pokerassistant.domain.pot.PotManager;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.result.HandResult;
import com.pokerassistant.domain.table.Seat;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

class HandSettlementServiceTest {

    private final HandSettlementService service =
            new HandSettlementService();

    @Test
    void shouldApplyWinnerPayoutToStack() {
        Seat seat1 = occupiedSeat(1, 100);
        Seat seat2 = occupiedSeat(2, 100);

        HandResult result = createResult(
                Map.of(),
                Set.of(1, 2),
                Map.of(1, 200L)
        );

        service.settle(result, Map.of(
                1, seat1,
                2, seat2
        ));

        assertThat(seat1.getStack()).isEqualTo(300);
        assertThat(seat2.getStack()).isEqualTo(100);
    }

    @Test
    void shouldApplyRefundToPlayerStack() {
        Seat seat1 = occupiedSeat(1, 100);

        HandResult result = createResult(
                Map.of(1, 50L),
                Set.of(1),
                Map.of(1, 250L)
        );

        service.settle(result, Map.of(1, seat1));

        assertThat(seat1.getStack()).isEqualTo(350);
    }

    @Test
    void shouldApplyPayoutAndRefundTogether() {
        Seat seat1 = occupiedSeat(1, 100);

        HandResult result = createResult(
                Map.of(1, 25L),
                Set.of(1, 2),
                Map.of(1, 225L)
        );

        service.settle(result, Map.of(1, seat1));

        assertThat(seat1.getStack()).isEqualTo(325);
    }

    @Test
    void shouldRejectUnknownSeatWithoutChangingOtherStacks() {
        Seat seat1 = occupiedSeat(1, 100);

        HandResult result = createResult(
                Map.of(),
                Set.of(2),
                Map.of(2, 200L)
        );

        assertThatThrownBy(() ->
                service.settle(result, Map.of(1, seat1))
        ).isInstanceOf(IllegalArgumentException.class);

        assertThat(seat1.getStack()).isEqualTo(100);
    }

    private HandResult createResult(
            Map<Integer, Long> refunds,
            Set<Integer> eligibleSeats,
            Map<Integer, Long> expectedPayouts
    ) {
        Pot pot = new Pot(
                1,
                200,
                eligibleSeats,
                eligibleSeats
        );

        HandResult result = HandResult.resolve(
                new PotManager.PotCalculation(
                        List.of(pot),
                        refunds
                ),
                Map.of(
                        1, List.of(
                                card(Rank.ACE, Suit.SPADES),
                                card(Rank.ACE, Suit.CLUBS)
                        ),
                        2, List.of(
                                card(Rank.KING, Suit.SPADES),
                                card(Rank.KING, Suit.CLUBS)
                        )
                ),
                List.of(
                        card(Rank.TWO, Suit.HEARTS),
                        card(Rank.THREE, Suit.DIAMONDS),
                        card(Rank.SEVEN, Suit.CLUBS),
                        card(Rank.NINE, Suit.SPADES),
                        card(Rank.JACK, Suit.HEARTS)
                ),
                1,
                new HandEvaluator()
        );

        assertThat(result.getPayouts())
                .isEqualTo(expectedPayouts);

        return result;
    }

    private Seat occupiedSeat(int number, long stack) {
        Seat seat = new Seat(number);
        seat.occupy(new Player("Player " + number), stack);
        return seat;
    }

    private Card card(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }
}
