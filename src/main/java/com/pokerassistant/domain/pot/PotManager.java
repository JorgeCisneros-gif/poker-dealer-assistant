package com.pokerassistant.domain.pot;

import com.pokerassistant.domain.player.PlayerParticipation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public class PotManager {

    public record PotCalculation(
            List<Pot> pots,
            Map<Integer, Long> refunds
    ) {
        public PotCalculation {
            pots = List.copyOf(pots);
            refunds = Collections.unmodifiableMap(
                    new LinkedHashMap<>(refunds)
            );
        }

        public long getTotalPotAmount() {
            return pots.stream()
                    .mapToLong(Pot::getAmount)
                    .reduce(0L, Math::addExact);
        }

        public long getTotalRefundAmount() {
            return refunds.values()
                    .stream()
                    .mapToLong(Long::longValue)
                    .reduce(0L, Math::addExact);
        }
    }

    /**
     * Calculates pots for a completed betting state. Any unmatched
     * contribution is returned to its owner.
     */
    public PotCalculation calculatePots(
            Map<Integer, Long> contributions,
            List<PlayerParticipation> participants
    ) {
        return calculatePots(contributions, participants, true);
    }

    /**
     * Calculates a provisional pot while betting is still open.
     * Unmatched contributions remain in the pot because another player
     * may still call or raise.
     */
    public PotCalculation calculatePots(
            Map<Integer, Long> contributions,
            List<PlayerParticipation> participants,
            boolean refundUncalled
    ) {
        Objects.requireNonNull(contributions, "Contributions cannot be null");
        Objects.requireNonNull(participants, "Participants cannot be null");

        if (participants.isEmpty()) {
            throw new IllegalArgumentException("At least one participant is required");
        }

        Map<Integer, PlayerParticipation> participantsBySeat = new LinkedHashMap<>();

        for (PlayerParticipation participant : participants) {
            Objects.requireNonNull(participant, "Participant cannot be null");
            int seatNumber = participant.getSeatNumber();

            if (participantsBySeat.putIfAbsent(seatNumber, participant) != null) {
                throw new IllegalArgumentException("Duplicate participant seat: " + seatNumber);
            }
        }

        for (Map.Entry<Integer, Long> entry : contributions.entrySet()) {
            if (!participantsBySeat.containsKey(entry.getKey())) {
                throw new IllegalArgumentException(
                        "Contribution belongs to an unknown seat: " + entry.getKey()
                );
            }
            if (entry.getValue() == null || entry.getValue() < 0) {
                throw new IllegalArgumentException("Contributions cannot be null or negative");
            }
        }

        Map<Integer, Long> normalizedContributions = new LinkedHashMap<>();
        for (int seatNumber : participantsBySeat.keySet()) {
            normalizedContributions.put(
                    seatNumber,
                    contributions.getOrDefault(seatNumber, 0L)
            );
        }

        TreeSet<Long> contributionLevels = new TreeSet<>(normalizedContributions.values());
        contributionLevels.remove(0L);

        List<Pot> pots = new ArrayList<>();
        Map<Integer, Long> refunds = new LinkedHashMap<>();
        long previousLevel = 0;
        int potNumber = 1;

        for (long level : contributionLevels) {
            long contributionDifference = level - previousLevel;
            Set<Integer> contributors = new LinkedHashSet<>();
            Set<Integer> eligiblePlayers = new LinkedHashSet<>();

            for (Map.Entry<Integer, Long> entry : normalizedContributions.entrySet()) {
                int seatNumber = entry.getKey();
                if (entry.getValue() >= level) {
                    contributors.add(seatNumber);
                    PlayerParticipation participant = participantsBySeat.get(seatNumber);
                    if (!participant.hasFolded()) {
                        eligiblePlayers.add(seatNumber);
                    }
                }
            }

            long layerAmount = Math.multiplyExact(
                    contributionDifference,
                    contributors.size()
            );

            if (contributors.size() == 1 && refundUncalled) {
                int seatNumber = contributors.iterator().next();
                refunds.merge(seatNumber, layerAmount, Math::addExact);
                previousLevel = level;
                continue;
            }

            if (eligiblePlayers.isEmpty()) {
                throw new IllegalStateException("A pot layer has no eligible player");
            }

            Pot pot = potNumber == 1
                    ? new Pot(potNumber, layerAmount, contributors, eligiblePlayers)
                    : new SidePot(potNumber, layerAmount, contributors, eligiblePlayers);

            pots.add(pot);
            potNumber++;
            previousLevel = level;
        }

        return new PotCalculation(pots, refunds);
    }
}
