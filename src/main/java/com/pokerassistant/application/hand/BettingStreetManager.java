
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingAction;
import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.table.PokerTable;
import com.pokerassistant.domain.table.Seat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class BettingStreetManager {

    private final List<PlayerParticipation> participants;
    private final Map<Integer, Seat> seatsByNumber;
    private final BettingRound.BettingStructure bettingStructure;
    private final long minimumBet;
    private final int dealerButtonSeatNumber;

    private final HandContributionTracker contributionTracker;

    private BettingRound currentRound;
    private Map<Integer, Long> lastCapturedContributions;

    public BettingStreetManager(
            HandSetupService.HandSetup handSetup,
            PokerTable table,
            BettingRound.BettingStructure bettingStructure,
            long minimumBet,
            HandContributionTracker contributionTracker
    ) {
        Objects.requireNonNull(handSetup, "Hand setup cannot be null");
        Objects.requireNonNull(table, "Table cannot be null");

        this.bettingStructure = Objects.requireNonNull(
                bettingStructure,
                "Betting structure cannot be null"
        );

        this.contributionTracker = Objects.requireNonNull(
                contributionTracker,
                "Contribution tracker cannot be null"
        );

        if (minimumBet <= 0) {
            throw new IllegalArgumentException(
                    "Minimum bet must be greater than zero"
            );
        }

        this.minimumBet = minimumBet;
        this.participants = handSetup.participants();
        this.dealerButtonSeatNumber =
                handSetup.positions().dealerButtonSeatNumber();

        this.seatsByNumber = new HashMap<>();

        for (PlayerParticipation participant : participants) {
            Seat seat = table.getSeat(participant.getSeatNumber());

            if (!seat.isOccupied()) {
                throw new IllegalArgumentException(
                        "Participant seat is not occupied"
                );
            }

            seatsByNumber.put(seat.getNumber(), seat);
        }

        this.currentRound = handSetup.bettingRound();

        this.lastCapturedContributions = new HashMap<>(
                currentRound.getStreetContributions()
        );

        contributionTracker.registerRound(currentRound);
    }

    public BettingRound getCurrentRound() {
        return currentRound;
    }

    public HandContributionTracker getContributionTracker() {
        return contributionTracker;
    }

    public void applyAction(
            PlayerParticipation participant,
            BettingAction action,
            long amount
    ) {
        currentRound.applyAction(participant, action, amount);
        captureNewContributions();
    }

    public boolean isCurrentRoundComplete() {
        return currentRound.isComplete();
    }

    public long getTotalPot() {
        return contributionTracker.getTotalContributions();
    }

    public BettingRound startNextStreet() {
        if (!currentRound.isComplete()) {
            throw new IllegalStateException(
                    "Current betting round is not complete"
            );
        }

        long initialPot = contributionTracker.getTotalContributions();

        int firstToAct = findFirstPostFlopPlayer();

        currentRound = new BettingRound(
                participants,
                seatsByNumber,
                bettingStructure,
                minimumBet,
                initialPot,
                firstToAct
        );

        lastCapturedContributions = new HashMap<>(
                currentRound.getStreetContributions()
        );

        return currentRound;
    }

    private void captureNewContributions() {
        Map<Integer, Long> currentContributions =
                currentRound.getStreetContributions();

        for (Map.Entry<Integer, Long> entry
                : currentContributions.entrySet()) {

            int seatNumber = entry.getKey();

            long currentAmount = entry.getValue();

            long previousAmount = lastCapturedContributions.getOrDefault(
                    seatNumber,
                    0L
            );

            if (currentAmount < previousAmount) {
                throw new IllegalStateException(
                        "Street contribution cannot decrease"
                );
            }

            long difference = currentAmount - previousAmount;

            if (difference > 0) {
                contributionTracker.registerContribution(
                        seatNumber,
                        difference
                );
            }
        }

        lastCapturedContributions = new HashMap<>(
                currentContributions
        );
    }

    private int findFirstPostFlopPlayer() {
        int capacity = seatsByNumber.keySet()
                .stream()
                .mapToInt(Integer::intValue)
                .max()
                .orElseThrow();

        for (int offset = 1; offset <= capacity; offset++) {
            int seatNumber =
                    ((dealerButtonSeatNumber - 1 + offset) % capacity) + 1;

            PlayerParticipation participant = findParticipant(seatNumber);

            if (participant != null
                    && participant.isActive()
                    && seatsByNumber.get(seatNumber).getStack() > 0) {

                return seatNumber;
            }
        }

        throw new IllegalStateException(
                "No player can act in the next betting round"
        );
    }

    private PlayerParticipation findParticipant(int seatNumber) {
        return participants.stream()
                .filter(participant ->
                        participant.getSeatNumber() == seatNumber
                )
                .findFirst()
                .orElse(null);
    }
}
