
package com.pokerassistant.domain.result;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.evaluator.HandEvaluator;
import com.pokerassistant.domain.evaluator.HandValue;
import com.pokerassistant.domain.pot.Pot;
import com.pokerassistant.domain.pot.PotManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

public class HandResult {

    public record PotAward(
            int potNumber,
            long potAmount,
            List<Integer> winnerSeatNumbers,
            Map<Integer, Long> payouts
    ) {

        public PotAward {
            if (potNumber <= 0) {
                throw new IllegalArgumentException(
                        "Pot number must be greater than zero"
                );
            }

            if (potAmount <= 0) {
                throw new IllegalArgumentException(
                        "Pot amount must be greater than zero"
                );
            }

            winnerSeatNumbers = List.copyOf(winnerSeatNumbers);
            payouts = Map.copyOf(payouts);
        }
    }

    private final List<PotAward> awards;
    private final Map<Integer, Long> payouts;

    private HandResult(
            List<PotAward> awards,
            Map<Integer, Long> payouts
    ) {
        this.awards = List.copyOf(awards);
        this.payouts = Map.copyOf(payouts);
    }

    public static HandResult resolve(
            PotManager.PotCalculation potCalculation,
            Map<Integer, List<Card>> holeCards,
            List<Card> communityCards,
            int buttonSeatNumber,
            HandEvaluator handEvaluator
    ) {

        Objects.requireNonNull(
                potCalculation,
                "Pot calculation cannot be null"
        );

        Objects.requireNonNull(
                holeCards,
                "Hole cards cannot be null"
        );

        Objects.requireNonNull(
                communityCards,
                "Community cards cannot be null"
        );

        Objects.requireNonNull(
                handEvaluator,
                "Hand evaluator cannot be null"
        );

        if (buttonSeatNumber <= 0) {
            throw new IllegalArgumentException(
                    "Button seat number must be greater than zero"
            );
        }

        if (communityCards.size() != 5) {
            throw new IllegalArgumentException(
                    "Exactly five community cards are required"
            );
        }

        List<Pot> pots = potCalculation.pots();

        if (pots.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one pot is required"
            );
        }

        List<PotAward> awards = new ArrayList<>();
        Map<Integer, Long> totalPayouts = new HashMap<>();

        for (Pot pot : pots) {

            Map<Integer, HandValue> evaluatedHands = new HashMap<>();

            HandValue bestHand = null;

            Set<Integer> eligibleSeats =
                    new TreeSet<>(pot.getEligibleSeatNumbers());

            for (Integer seatNumber : eligibleSeats) {

                List<Card> playerHoleCards = holeCards.get(seatNumber);

                if (playerHoleCards == null) {
                    throw new IllegalArgumentException(
                            "Missing hole cards for seat " + seatNumber
                    );
                }

                if (playerHoleCards.size() != 2) {
                    throw new IllegalArgumentException(
                            "Exactly two hole cards are required for seat "
                                    + seatNumber
                    );
                }

                List<Card> sevenCards = new ArrayList<>(
                        playerHoleCards
                );

                sevenCards.addAll(communityCards);

                HandValue handValue =
                        handEvaluator.evaluate(sevenCards);

                evaluatedHands.put(seatNumber, handValue);

                if (bestHand == null
                        || handValue.compareTo(bestHand) > 0) {

                    bestHand = handValue;
                }
            }

            if (bestHand == null) {
                throw new IllegalStateException(
                        "No eligible hand was evaluated"
                );
            }

            /*
             * Use a final reference for the lambda expression.
             * bestHand is reassigned during hand evaluation,
             * so it cannot be used directly inside the lambda.
             */
            HandValue winningHand = bestHand;

            List<Integer> winners = evaluatedHands.entrySet()
                    .stream()
                    .filter(entry ->
                            entry.getValue().compareTo(winningHand) == 0
                    )
                    .map(Map.Entry::getKey)
                    .sorted()
                    .toList();

            Map<Integer, Long> potPayouts = distributePot(
                    pot.getAmount(),
                    winners,
                    buttonSeatNumber
            );

            potPayouts.forEach((seatNumber, amount) ->
                    totalPayouts.merge(
                            seatNumber,
                            amount,
                            Math::addExact
                    )
            );

            awards.add(
                    new PotAward(
                            pot.getPotNumber(),
                            pot.getAmount(),
                            winners,
                            potPayouts
                    )
            );
        }

        return new HandResult(
                awards,
                totalPayouts
        );
    }

    private static Map<Integer, Long> distributePot(
            long potAmount,
            List<Integer> winners,
            int buttonSeatNumber
    ) {

        if (winners == null || winners.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one winner is required"
            );
        }

        if (potAmount <= 0) {
            throw new IllegalArgumentException(
                    "Pot amount must be greater than zero"
            );
        }

        int winnerCount = winners.size();

        long share = potAmount / winnerCount;
        long remainder = potAmount % winnerCount;

        Map<Integer, Long> payouts = new LinkedHashMap<>();

        List<Integer> clockwiseWinners = winners.stream()
                .distinct()
                .sorted(Comparator.comparingInt(seatNumber ->
                        getClockwiseDistance(
                                buttonSeatNumber,
                                seatNumber
                        )
                ))
                .toList();

        for (Integer seatNumber : clockwiseWinners) {

            long amount = share;

            /*
             * Odd chips are awarded one at a time,
             * starting with the first winner clockwise
             * from the button.
             */
            if (remainder > 0) {
                amount++;
                remainder--;
            }

            payouts.put(seatNumber, amount);
        }

        return payouts;
    }

    private static int getClockwiseDistance(
            int buttonSeatNumber,
            int seatNumber
    ) {

        if (seatNumber > buttonSeatNumber) {
            return seatNumber - buttonSeatNumber;
        }

        return Integer.MAX_VALUE
                - buttonSeatNumber
                + seatNumber;
    }

    public List<PotAward> getAwards() {
        return awards;
    }

    public Map<Integer, Long> getPayouts() {
        return payouts;
    }

    public long getTotalDistributed() {
        return payouts.values()
                .stream()
                .mapToLong(Long::longValue)
                .sum();
    }

    public Set<Integer> getWinnerSeatNumbers() {
        return payouts.keySet()
                .stream()
                .collect(Collectors.toUnmodifiableSet());
    }
}
