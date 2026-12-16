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

    public record PotCalculation(List<Pot> pots, Map<Integer, Long> refunds) {
        public PotCalculation {
            pots = List.copyOf(pots);
            refunds = Collections.unmodifiableMap(new LinkedHashMap<>(refunds));
        }

        public long getTotalPotAmount() {
            return pots.stream().mapToLong(Pot::getAmount).reduce(0L, Math::addExact);
        }

        public long getTotalRefundAmount() {
            return refunds.values().stream().mapToLong(Long::longValue).reduce(0L, Math::addExact);
        }
    }

    public PotCalculation calculatePots(
            Map<Integer, Long> contributions,
            List<PlayerParticipation> participants
    ) {
        return calculatePots(contributions, participants, true);
    }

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

        Map<Integer, Long> normalized = new LinkedHashMap<>();
        participantsBySeat.keySet().forEach(seat ->
                normalized.put(seat, contributions.getOrDefault(seat, 0L))
        );

        if (!refundUncalled) {
            return calculateProvisionalPot(normalized, participantsBySeat);
        }

        return calculateFinalPots(normalized, participantsBySeat);
    }

    private PotCalculation calculateProvisionalPot(
            Map<Integer, Long> contributions,
            Map<Integer, PlayerParticipation> participantsBySeat
    ) {
        long total = contributions.values().stream()
                .mapToLong(Long::longValue)
                .reduce(0L, Math::addExact);

        if (total == 0) {
            return new PotCalculation(List.of(), Map.of());
        }

        Set<Integer> contributors = new LinkedHashSet<>();
        contributions.forEach((seat, amount) -> {
            if (amount > 0) {
                contributors.add(seat);
            }
        });

        Set<Integer> eligible = new LinkedHashSet<>();
        participantsBySeat.forEach((seat, participant) -> {
            if (!participant.hasFolded()) {
                eligible.add(seat);
            }
        });

        if (eligible.isEmpty()) {
            throw new IllegalStateException("A provisional pot has no eligible player");
        }

        return new PotCalculation(
                List.of(new Pot(1, total, contributors, eligible)),
                Map.of()
        );
    }

    private PotCalculation calculateFinalPots(
            Map<Integer, Long> contributions,
            Map<Integer, PlayerParticipation> participantsBySeat
    ) {
        TreeSet<Long> levels = new TreeSet<>(contributions.values());
        levels.remove(0L);

        List<Pot> pots = new ArrayList<>();
        Map<Integer, Long> refunds = new LinkedHashMap<>();
        long previousLevel = 0;
        int potNumber = 1;

        for (long level : levels) {
            long difference = level - previousLevel;
            Set<Integer> contributors = new LinkedHashSet<>();
            Set<Integer> eligible = new LinkedHashSet<>();

            for (Map.Entry<Integer, Long> entry : contributions.entrySet()) {
                int seat = entry.getKey();
                if (entry.getValue() >= level) {
                    contributors.add(seat);
                    if (!participantsBySeat.get(seat).hasFolded()) {
                        eligible.add(seat);
                    }
                }
            }

            long layerAmount = Math.multiplyExact(difference, contributors.size());

            if (contributors.size() == 1) {
                int seat = contributors.iterator().next();
                refunds.merge(seat, layerAmount, Math::addExact);
                previousLevel = level;
                continue;
            }

            if (eligible.isEmpty()) {
                throw new IllegalStateException("A pot layer has no eligible player");
            }

            Pot pot = potNumber == 1
                    ? new Pot(potNumber, layerAmount, contributors, eligible)
                    : new SidePot(potNumber, layerAmount, contributors, eligible);

            pots.add(pot);
            potNumber++;
            previousLevel = level;
        }

        return new PotCalculation(pots, refunds);
    }
}
