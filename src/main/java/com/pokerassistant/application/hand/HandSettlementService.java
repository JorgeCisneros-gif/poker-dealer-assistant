
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.result.HandResult;
import com.pokerassistant.domain.table.Seat;

import java.util.Map;
import java.util.Objects;

public class HandSettlementService {

    public void settle(
            HandResult result,
            Map<Integer, Seat> seatsByNumber
    ) {
        Objects.requireNonNull(result, "Hand result cannot be null");
        Objects.requireNonNull(seatsByNumber, "Seats cannot be null");

        Map<Integer, Long> payouts = result.getPayouts();

        // Validate every payment before modifying any stack.
        for (Map.Entry<Integer, Long> entry : payouts.entrySet()) {
            Integer seatNumber = entry.getKey();
            Long amount = entry.getValue();

            if (seatNumber == null || amount == null || amount <= 0) {
                throw new IllegalArgumentException("Invalid payout");
            }

            Seat seat = seatsByNumber.get(seatNumber);

            if (seat == null || !seat.isOccupied()) {
                throw new IllegalArgumentException(
                        "Invalid or empty seat: " + seatNumber
                );
            }

            Math.addExact(seat.getStack(), amount);
        }

        // Apply payments only after all validations succeed.
        payouts.forEach((seatNumber, amount) ->
                seatsByNumber.get(seatNumber).addChips(amount)
        );
    }
}
