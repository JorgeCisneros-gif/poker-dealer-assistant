
package com.pokerassistant.domain.evaluator;

import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.card.Suit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class HandEvaluator {

    private static final int REQUIRED_CARDS = 5;

    public HandValue evaluate(List<Card> cards) {
        validateCards(cards);

        if (cards.size() == REQUIRED_CARDS) {
            return evaluateFive(cards);
        }

        HandValue bestHand = null;

        int size = cards.size();

        // Enumerate every possible five-card combination.
        for (int a = 0; a < size - 4; a++) {
            for (int b = a + 1; b < size - 3; b++) {
                for (int c = b + 1; c < size - 2; c++) {
                    for (int d = c + 1; d < size - 1; d++) {
                        for (int e = d + 1; e < size; e++) {

                            List<Card> combination = List.of(
                                    cards.get(a),
                                    cards.get(b),
                                    cards.get(c),
                                    cards.get(d),
                                    cards.get(e)
                            );

                            HandValue candidate = evaluateFive(combination);

                            if (bestHand == null
                                    || candidate.compareTo(bestHand) > 0) {
                                bestHand = candidate;
                            }
                        }
                    }
                }
            }
        }

        if (bestHand == null) {
            throw new IllegalStateException(
                    "Could not evaluate a valid five-card combination"
            );
        }

        return bestHand;
    }

    private HandValue evaluateFive(List<Card> cards) {

        Map<Integer, Long> rankCounts = cards.stream()
                .collect(Collectors.groupingBy(
                        card -> card.rank().getValue(),
                        Collectors.counting()
                ));

        List<Map.Entry<Integer, Long>> groups = rankCounts.entrySet()
                .stream()
                .sorted(
                        Map.Entry.<Integer, Long>comparingByValue()
                                .reversed()
                                .thenComparing(
                                        Map.Entry.comparingByKey(
                                                Comparator.reverseOrder()
                                        )
                                )
                )
                .toList();

        // 1. Straight Flush
        for (Suit suit : Suit.values()) {

            List<Integer> suitedRanks = cards.stream()
                    .filter(card -> card.suit() == suit)
                    .map(card -> card.rank().getValue())
                    .toList();

            if (suitedRanks.size() == 5) {

                int straightHigh = findStraightHigh(suitedRanks);

                if (straightHigh > 0) {
                    return new HandValue(
                            HandCategory.STRAIGHT_FLUSH,
                            List.of(straightHigh)
                    );
                }
            }
        }

        // 2. Four of a Kind
        List<Integer> fourOfAKind = ranksWithCount(groups, 4);

        if (!fourOfAKind.isEmpty()) {

            int four = fourOfAKind.get(0);
            int kicker = highestRankExcluding(rankCounts, List.of(four));

            return new HandValue(
                    HandCategory.FOUR_OF_A_KIND,
                    List.of(four, kicker)
            );
        }

        // 3. Full House
        List<Integer> threeOfAKind = ranksWithCount(groups, 3);
        List<Integer> pairs = ranksWithCount(groups, 2);

        if (!threeOfAKind.isEmpty() && !pairs.isEmpty()) {

            return new HandValue(
                    HandCategory.FULL_HOUSE,
                    List.of(
                            threeOfAKind.get(0),
                            pairs.get(0)
                    )
            );
        }

        // 4. Flush
        for (Suit suit : Suit.values()) {

            List<Integer> suitedRanks = cards.stream()
                    .filter(card -> card.suit() == suit)
                    .map(card -> card.rank().getValue())
                    .sorted(Comparator.reverseOrder())
                    .toList();

            if (suitedRanks.size() == 5) {
                return new HandValue(
                        HandCategory.FLUSH,
                        suitedRanks
                );
            }
        }

        // 5. Straight
        int straightHigh = findStraightHigh(
                cards.stream()
                        .map(card -> card.rank().getValue())
                        .toList()
        );

        if (straightHigh > 0) {
            return new HandValue(
                    HandCategory.STRAIGHT,
                    List.of(straightHigh)
            );
        }

        // 6. Three of a Kind
        if (!threeOfAKind.isEmpty()) {

            int three = threeOfAKind.get(0);

            List<Integer> kickers = highestRanksExcluding(
                    rankCounts,
                    List.of(three),
                    2
            );

            List<Integer> values = new ArrayList<>();
            values.add(three);
            values.addAll(kickers);

            return new HandValue(
                    HandCategory.THREE_OF_A_KIND,
                    values
            );
        }

        // 7. Two Pair
        if (pairs.size() == 2) {

            int highPair = pairs.get(0);
            int lowPair = pairs.get(1);

            int kicker = highestRankExcluding(
                    rankCounts,
                    List.of(highPair, lowPair)
            );

            return new HandValue(
                    HandCategory.TWO_PAIR,
                    List.of(highPair, lowPair, kicker)
            );
        }

        // 8. One Pair
        if (pairs.size() == 1) {

            int pair = pairs.get(0);

            List<Integer> kickers = highestRanksExcluding(
                    rankCounts,
                    List.of(pair),
                    3
            );

            List<Integer> values = new ArrayList<>();
            values.add(pair);
            values.addAll(kickers);

            return new HandValue(
                    HandCategory.ONE_PAIR,
                    values
            );
        }

        // 9. High Card
        List<Integer> highCards = rankCounts.keySet()
                .stream()
                .sorted(Comparator.reverseOrder())
                .toList();

        return new HandValue(
                HandCategory.HIGH_CARD,
                highCards
        );
    }

    private void validateCards(List<Card> cards) {

        Objects.requireNonNull(cards, "Cards cannot be null");

        if (cards.size() < 5 || cards.size() > 7) {
            throw new IllegalArgumentException(
                    "Hand evaluation requires between 5 and 7 cards"
            );
        }

        if (cards.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Cards cannot contain null values"
            );
        }

        if (new HashSet<>(cards).size() != cards.size()) {
            throw new IllegalArgumentException(
                    "Duplicate cards are not allowed"
            );
        }
    }

    private List<Integer> ranksWithCount(
            List<Map.Entry<Integer, Long>> groups,
            long count
    ) {
        return groups.stream()
                .filter(entry -> entry.getValue() == count)
                .map(Map.Entry::getKey)
                .toList();
    }

    private int highestRankExcluding(
            Map<Integer, Long> rankCounts,
            List<Integer> excludedRanks
    ) {
        return highestRanksExcluding(
                rankCounts,
                excludedRanks,
                1
        ).get(0);
    }

    private List<Integer> highestRanksExcluding(
            Map<Integer, Long> rankCounts,
            List<Integer> excludedRanks,
            int limit
    ) {
        return rankCounts.keySet()
                .stream()
                .filter(rank -> !excludedRanks.contains(rank))
                .sorted(Comparator.reverseOrder())
                .limit(limit)
                .toList();
    }

    private int findStraightHigh(List<Integer> ranks) {

        Set<Integer> uniqueRanks = new HashSet<>(ranks);

        // Ace can also be used as value 1 in A-2-3-4-5.
        if (uniqueRanks.contains(14)) {
            uniqueRanks.add(1);
        }

        for (int high = 14; high >= 5; high--) {

            boolean isStraight = true;

            for (int offset = 0; offset < 5; offset++) {

                if (!uniqueRanks.contains(high - offset)) {
                    isStraight = false;
                    break;
                }
            }

            if (isStraight) {
                return high;
            }
        }

        return 0;
    }
}
