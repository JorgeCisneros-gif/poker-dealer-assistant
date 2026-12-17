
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
    private final int tableCapacity;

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
        this.participants = List.copyOf(handSetup.participants());
        this.dealerButtonSeatNumber =
                handSetup.positions().dealerButtonSeatNumber();
        this.tableCapacity = table.getCapacity();

        this.seatsByNumber = new HashMap<>();

        for (PlayerParticipation participant : participants) {
            Seat seat = table.getSeat(participant.getSeatNumber());

            if (!seat.isOccupied()) {
                throw new IllegalArgumentException(
                        "Participant seat is not occupied"
                );
            }

            if (!seat.getPlayer().getId().equals(
                    participant.getPlayer().getId()
            )) {
                throw new IllegalArgumentException(
                        "Seat player does not match participant"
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

    /**
     * Rebuilds the street manager around a restored round and cumulative
     * hand contributions. The initial constructor registration is discarded
     * so the current street is not counted twice.
     */
    public BettingStreetManager(
            HandSetupService.HandSetup handSetup,
            PokerTable table,
            BettingRound.BettingStructure bettingStructure,
            long minimumBet,
            HandContributionTracker contributionTracker,
            Map<Integer, Long> cumulativeContributions
    ) {
        this(handSetup, table, bettingStructure, minimumBet, contributionTracker);
        Objects.requireNonNull(cumulativeContributions, "Cumulative contributions cannot be null");
        contributionTracker.clear();
        cumulativeContributions.forEach((seatNumber, amount) -> {
            if (seatNumber == null || amount == null || amount < 0) {
                throw new IllegalArgumentException("Invalid cumulative contribution");
            }
            if (amount > 0) {
                contributionTracker.registerContribution(seatNumber, amount);
            }
        });
        Map<Integer, Long> currentStreet = currentRound.getStreetContributions();
        for (Map.Entry<Integer, Long> entry : currentStreet.entrySet()) {
            long cumulative = contributionTracker.getContribution(entry.getKey());
            if (cumulative < entry.getValue()) {
                throw new IllegalArgumentException(
                        "Cumulative contribution is below current street contribution"
                );
            }
        }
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

    /**
     * Indicates whether at least two players can still participate
     * in betting during the next street.
     *
     * ALL_IN players remain in the hand but cannot perform actions.
     */
    public boolean hasEnoughPlayersToContinueBetting() {
        return participants.stream()
                .filter(PlayerParticipation::isActive)
                .filter(participant ->
                        seatsByNumber.get(
                                participant.getSeatNumber()
                        ).getStack() > 0
                )
                .count() >= 2;
    }

    /**
     * Starts the next betting street.
     *
     * A new betting round is not created when fewer than two
     * players have chips available to act.
     */
    public BettingRound startNextStreet() {
        if (!currentRound.isComplete()) {
            throw new IllegalStateException(
                    "Current betting round is not complete"
            );
        }

        if (!hasEnoughPlayersToContinueBetting()) {
            throw new IllegalStateException(
                    "Not enough players can act in the next street. "
                            + "Continue dealing community cards "
                            + "without starting another betting round."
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

        for (int offset = 1; offset <= tableCapacity; offset++) {

            int seatNumber =
                    ((dealerButtonSeatNumber - 1 + offset)
                            % tableCapacity) + 1;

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
