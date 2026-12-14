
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

    /**
     * Total payouts including pot winnings and refunds.
     */
    private final Map<Integer, Long> payouts;

    /**
     * Uncalled contributions returned to players.
     */
    private final Map<Integer, Long> refunds;

    private HandResult(
            List<PotAward> awards,
            Map<Integer, Long> payouts,
            Map<Integer, Long> refunds
    ) {
        this.awards = List.copyOf(awards);
        this.payouts = Map.copyOf(payouts);
        this.refunds = Map.copyOf(refunds);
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

        /*
         * Refund uncalled contributions.
         *
         * Refunds are added to total payouts but are not considered
         * winnings or PotAwards.
         */
        Map<Integer, Long> refunds = new LinkedHashMap<>();

        for (Map.Entry<Integer, Long> entry
                : potCalculation.refunds().entrySet()) {

            int seatNumber = entry.getKey();
            long amount = entry.getValue();

            if (seatNumber <= 0) {
                throw new IllegalArgumentException(
                        "Refund seat number must be greater than zero"
                );
            }

            if (amount == 0) {
                continue;
            }

            if (amount < 0) {
                throw new IllegalArgumentException(
                        "Refund amount cannot be negative"
                );
            }

            refunds.put(seatNumber, amount);

            totalPayouts.merge(
                    seatNumber,
                    amount,
                    Math::addExact
            );
        }

        return new HandResult(
                awards,
                totalPayouts,
                refunds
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

        List<Integer> clockwiseWinners = winners.stream()
                .distinct()
                .sorted(Comparator.comparingInt(seatNumber ->
                        getClockwiseDistance(
                                buttonSeatNumber,
                                seatNumber
                        )
                ))
                .toList();

        int winnerCount = clockwiseWinners.size();

        long share = potAmount / winnerCount;
        long remainder = potAmount % winnerCount;

        Map<Integer, Long> payouts = new LinkedHashMap<>();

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

    /**
     * Returns total payments including pot winnings and refunds.
     */
    public Map<Integer, Long> getPayouts() {
        return payouts;
    }

    public Map<Integer, Long> getRefunds() {
        return refunds;
    }

    public long getTotalDistributed() {
        return payouts.values()
                .stream()
                .mapToLong(Long::longValue)
                .reduce(0L, Math::addExact);
    }

    /**
     * Only actual pot winners are returned.
     * Players receiving refunds are not considered winners.
     */
    public Set<Integer> getWinnerSeatNumbers() {
        return awards.stream()
                .flatMap(award ->
                        award.winnerSeatNumbers().stream()
                )
                .collect(Collectors.toUnmodifiableSet());
    }
    public static HandResult resolveByFold(
            PotManager.PotCalculation potCalculation,
            int winnerSeatNumber
    ) {
        Objects.requireNonNull(
                potCalculation,
                "Pot calculation cannot be null"
        );

        if (winnerSeatNumber <= 0) {
            throw new IllegalArgumentException(
                    "Winner seat number must be greater than zero"
            );
        }

        List<PotAward> awards = new ArrayList<>();
        Map<Integer, Long> totalPayouts = new LinkedHashMap<>();

        for (Pot pot : potCalculation.pots()) {

            if (!pot.getEligibleSeatNumbers().contains(winnerSeatNumber)) {
                throw new IllegalStateException(
                        "Winner is not eligible for pot "
                                + pot.getPotNumber()
                );
            }

            if (pot.getEligibleSeatNumbers().size() != 1) {
                throw new IllegalStateException(
                        "A fold result must have exactly one eligible player "
                                + "for pot " + pot.getPotNumber()
                );
            }

            Map<Integer, Long> potPayouts =
                    Map.of(winnerSeatNumber, pot.getAmount());

            awards.add(new PotAward(
                    pot.getPotNumber(),
                    pot.getAmount(),
                    List.of(winnerSeatNumber),
                    potPayouts
            ));

            totalPayouts.merge(
                    winnerSeatNumber,
                    pot.getAmount(),
                    Math::addExact
            );
        }

        Map<Integer, Long> refunds = new LinkedHashMap<>();

        potCalculation.refunds().forEach((seatNumber, amount) -> {
            if (seatNumber == null || seatNumber <= 0
                    || amount == null || amount < 0) {
                throw new IllegalArgumentException(
                        "Invalid refund"
                );
            }

            if (amount > 0) {
                refunds.put(seatNumber, amount);

                totalPayouts.merge(
                        seatNumber,
                        amount,
                        Math::addExact
                );
            }
        });

        return new HandResult(
                awards,
                totalPayouts,
                refunds
        );
    }
}
