
package com.pokerassistant.domain.betting;

import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.table.Seat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

public class BettingRound {

    public enum BettingStructure {
        NO_LIMIT,
        POT_LIMIT,
        FIXED_LIMIT
    }

    private final Map<Integer, PlayerParticipation> participantsBySeat;
    private final Map<Integer, Seat> seats;
    private final Map<Integer, Long> streetContributions;
    private final Map<Integer, Long> betAtLastAction;

    private final Set<Integer> pendingPlayers;
    private final Set<Integer> raiseRights;

    private final BettingStructure structure;
    private final long minimumBet;
    private final long initialPot;
    private final int firstToActSeatNumber;

    private long currentBet;
    private long lastFullRaiseSize;

    private boolean actionStarted;

    public BettingRound(
            List<PlayerParticipation> participants,
            Map<Integer, Seat> seats,
            BettingStructure structure,
            long minimumBet,
            long initialPot,
            int firstToActSeatNumber
    ) {
        Objects.requireNonNull(participants, "Participants cannot be null");
        Objects.requireNonNull(seats, "Seats cannot be null");

        this.structure = Objects.requireNonNull(
                structure,
                "Betting structure cannot be null"
        );

        if (participants.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one participant is required"
            );
        }

        if (minimumBet <= 0) {
            throw new IllegalArgumentException(
                    "Minimum bet must be greater than zero"
            );
        }

        if (initialPot < 0) {
            throw new IllegalArgumentException(
                    "Initial pot cannot be negative"
            );
        }

        if (firstToActSeatNumber <= 0) {
            throw new IllegalArgumentException(
                    "First to act seat number must be greater than zero"
            );
        }

        this.minimumBet = minimumBet;
        this.initialPot = initialPot;
        this.firstToActSeatNumber = firstToActSeatNumber;

        this.participantsBySeat = new TreeMap<>();
        this.seats = new LinkedHashMap<>();
        this.streetContributions = new TreeMap<>();
        this.betAtLastAction = new TreeMap<>();

        this.pendingPlayers = new LinkedHashSet<>();
        this.raiseRights = new LinkedHashSet<>();

        for (PlayerParticipation participation : participants) {
            Objects.requireNonNull(
                    participation,
                    "Participant cannot be null"
            );

            int seatNumber = participation.getSeatNumber();

            if (participantsBySeat.putIfAbsent(
                    seatNumber,
                    participation
            ) != null) {
                throw new IllegalArgumentException(
                        "Duplicate participant seat: " + seatNumber
                );
            }

            Seat seat = seats.get(seatNumber);

            if (seat == null) {
                throw new IllegalArgumentException(
                        "No seat found for participant: " + seatNumber
                );
            }

            if (!seat.isOccupied()) {
                throw new IllegalArgumentException(
                        "Participant seat is not occupied: " + seatNumber
                );
            }

            if (!seat.getPlayer().getId().equals(
                    participation.getPlayer().getId()
            )) {
                throw new IllegalArgumentException(
                        "Seat player does not match participant: " + seatNumber
                );
            }

            this.seats.put(seatNumber, seat);
            this.streetContributions.put(seatNumber, 0L);
        }

        if (!participantsBySeat.containsKey(firstToActSeatNumber)) {
            throw new IllegalArgumentException(
                    "First to act seat is not a participant"
            );
        }

        this.currentBet = 0;
        this.lastFullRaiseSize = minimumBet;
        this.actionStarted = false;

        for (PlayerParticipation participation : participants) {
            if (participation.isActive()
                    && getSeat(participation).getStack() > 0) {

                int seatNumber = participation.getSeatNumber();

                pendingPlayers.add(seatNumber);
                raiseRights.add(seatNumber);
            }
        }

        if (pendingPlayers.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one participant must have chips to act"
            );
        }
    }

    /**
     * Registers a blind or another forced contribution before the first action.
     *
     * The amount is deducted from the player's stack and added to the
     * contribution of the current betting round.
     */
    public void postBlind(
            PlayerParticipation participation,
            long amount
    ) {
        if (actionStarted) {
            throw new IllegalStateException(
                    "Blinds cannot be posted after the first action"
            );
        }

        PlayerParticipation registered = requireParticipant(participation);

        if (!registered.isActive()) {
            throw new IllegalStateException(
                    "Only active players can post blinds"
            );
        }

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Blind amount must be greater than zero"
            );
        }

        Seat seat = getSeat(registered);

        if (amount > seat.getStack()) {
            throw new IllegalArgumentException(
                    "Blind amount exceeds player's stack"
            );
        }

        long newContribution = Math.addExact(
                getContribution(registered),
                amount
        );

        // Validate calculations before modifying the seat.
        Math.addExact(getTotalPot(), amount);

        seat.removeChips(amount);

        streetContributions.put(
                registered.getSeatNumber(),
                newContribution
        );

        currentBet = Math.max(currentBet, newContribution);

        if (seat.getStack() == 0) {
            registered.goAllIn();
            pendingPlayers.remove(registered.getSeatNumber());
            raiseRights.remove(registered.getSeatNumber());
        }
    }

    /**
     * Applies an action for the player whose turn it currently is.
     *
     * For BET and RAISE, amount represents the total additional chips
     * committed by the player in this action, including the call portion.
     *
     * For CHECK, CALL, FOLD and ALL_IN, amount is ignored.
     */
    public void applyAction(
            PlayerParticipation participation,
            BettingAction action,
            long amount
    ) {
        PlayerParticipation registered = requireParticipant(participation);

        Objects.requireNonNull(action, "Action cannot be null");

        int seatNumber = registered.getSeatNumber();

        if (isComplete()) {
            throw new IllegalStateException(
                    "Betting round is already complete"
            );
        }

        if (!registered.isActive()) {
            throw new IllegalStateException(
                    "Only active players can perform actions"
            );
        }

        if (!pendingPlayers.contains(seatNumber)) {
            throw new IllegalStateException(
                    "Player has already acted or cannot act"
            );
        }

        if (getCurrentPlayer() != registered) {
            throw new IllegalStateException(
                    "It is not this player's turn"
            );
        }

        // Each action validates its requirements before changing state.
        switch (action) {
            case CHECK -> check(registered);
            case BET -> bet(registered, amount);
            case CALL -> call(registered);
            case RAISE -> raise(registered, amount);
            case FOLD -> fold(registered);
            case ALL_IN -> allIn(registered);
        }

        actionStarted = true;

        if (registered.isActive()) {
            betAtLastAction.put(
                    seatNumber,
                    currentBet
            );
        }

        pendingPlayers.remove(seatNumber);

        removePlayersWhoCannotAct();
        refreshRaiseRightsAfterShortRaises();
    }

    private void check(PlayerParticipation participation) {
        long amountToCall = getAmountToCall(participation);

        if (amountToCall > 0) {
            throw new IllegalStateException(
                    "Cannot check while there is an outstanding bet"
            );
        }
    }

    private void bet(
            PlayerParticipation participation,
            long amount
    ) {
        if (currentBet > 0) {
            throw new IllegalStateException(
                    "A bet already exists; use RAISE instead"
            );
        }

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Bet amount must be greater than zero"
            );
        }

        Seat seat = getSeat(participation);

        if (amount > seat.getStack()) {
            throw new IllegalArgumentException(
                    "Bet exceeds player's stack"
            );
        }

        boolean allIn = amount == seat.getStack();

        if (amount < minimumBet && !allIn) {
            throw new IllegalArgumentException(
                    "Bet is below the minimum bet"
            );
        }

        if (structure == BettingStructure.POT_LIMIT
                && amount > getTotalPot()) {
            throw new IllegalArgumentException(
                    "Bet exceeds the pot-limit maximum"
            );
        }

        if (structure == BettingStructure.FIXED_LIMIT
                && amount > minimumBet) {
            throw new IllegalArgumentException(
                    "Fixed limit does not allow bets above the configured amount"
            );
        }

        long newContribution = Math.addExact(
                getContribution(participation),
                amount
        );

        seat.removeChips(amount);

        streetContributions.put(
                participation.getSeatNumber(),
                newContribution
        );

        currentBet = newContribution;

        if (amount >= minimumBet) {
            lastFullRaiseSize = amount;
            resetActionAfterFullRaise(participation);
        }

        if (seat.getStack() == 0) {
            participation.goAllIn();
            pendingPlayers.remove(participation.getSeatNumber());
            raiseRights.remove(participation.getSeatNumber());
        }
    }

    private void call(PlayerParticipation participation) {
        long amountToCall = getAmountToCall(participation);

        if (amountToCall <= 0) {
            throw new IllegalStateException(
                    "There is no outstanding bet to call"
            );
        }

        Seat seat = getSeat(participation);

        long amount = Math.min(amountToCall, seat.getStack());

        commitChips(participation, amount);

        if (seat.getStack() == 0) {
            participation.goAllIn();
            raiseRights.remove(participation.getSeatNumber());
        }
    }

    private void raise(
            PlayerParticipation participation,
            long amount
    ) {
        if (currentBet <= 0) {
            throw new IllegalStateException(
                    "There is no bet to raise"
            );
        }

        int seatNumber = participation.getSeatNumber();

        if (!raiseRights.contains(seatNumber)) {
            throw new IllegalStateException(
                    "Player's right to raise has not been reopened"
            );
        }

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Raise amount must be greater than zero"
            );
        }

        Seat seat = getSeat(participation);

        if (amount > seat.getStack()) {
            throw new IllegalArgumentException(
                    "Raise exceeds player's stack"
            );
        }

        long callAmount = getAmountToCall(participation);

        long minimumRequired = Math.addExact(
                callAmount,
                lastFullRaiseSize
        );

        boolean allIn = amount == seat.getStack();

        if (amount < minimumRequired && !allIn) {
            throw new IllegalArgumentException(
                    "Raise is below the minimum raise"
            );
        }

        long maximumAllowed = getMaximumRaiseAmount(callAmount);

        if (amount > maximumAllowed) {
            throw new IllegalArgumentException(
                    "Raise exceeds the maximum allowed amount"
            );
        }

        if (structure == BettingStructure.FIXED_LIMIT
                && amount != minimumRequired
                && !(allIn && amount < minimumRequired)) {

            throw new IllegalArgumentException(
                    "Fixed limit requires the configured raise amount"
            );
        }

        long newContribution = Math.addExact(
                getContribution(participation),
                amount
        );

        long newCurrentBet = newContribution;

        long raiseSize = newCurrentBet - currentBet;

        seat.removeChips(amount);

        streetContributions.put(
                seatNumber,
                newContribution
        );

        currentBet = newCurrentBet;

        if (raiseSize >= lastFullRaiseSize) {
            lastFullRaiseSize = raiseSize;
            resetActionAfterFullRaise(participation);
        } else {
            registerShortRaise(participation);
        }

        if (seat.getStack() == 0) {
            participation.goAllIn();
            pendingPlayers.remove(seatNumber);
            raiseRights.remove(seatNumber);
        }
    }

    private void fold(PlayerParticipation participation) {
        participation.fold();

        pendingPlayers.remove(participation.getSeatNumber());
        raiseRights.remove(participation.getSeatNumber());
    }

    private void allIn(PlayerParticipation participation) {
        Seat seat = getSeat(participation);

        long amount = seat.getStack();

        if (amount <= 0) {
            throw new IllegalStateException(
                    "Player has no chips remaining"
            );
        }

        long callAmount = getAmountToCall(participation);

        long newContribution = Math.addExact(
                getContribution(participation),
                amount
        );

        boolean isRaise = newContribution > currentBet;

        long raiseSize = isRaise
                ? newContribution - currentBet
                : 0;

        if (isRaise && !raiseRights.contains(
                participation.getSeatNumber()
        )) {
            throw new IllegalStateException(
                    "Player's right to raise has not been reopened"
            );
        }

        if (isRaise && raiseSize < lastFullRaiseSize
                && structure == BettingStructure.FIXED_LIMIT) {

            // A short all-in is permitted, but an oversized one is not.
            long maximumFixedRaise = Math.addExact(
                    callAmount,
                    lastFullRaiseSize
            );

            if (amount > maximumFixedRaise) {
                throw new IllegalArgumentException(
                        "Fixed limit does not allow an oversized all-in raise"
                );
            }
        }

        if (isRaise) {
            long maximumAllowed = getMaximumRaiseAmount(callAmount);

            if (amount > maximumAllowed) {
                throw new IllegalArgumentException(
                        "All-in exceeds the maximum allowed amount"
                );
            }
        }

        seat.removeChips(amount);

        streetContributions.put(
                participation.getSeatNumber(),
                newContribution
        );

        if (isRaise) {
            currentBet = newContribution;

            if (raiseSize >= lastFullRaiseSize) {
                lastFullRaiseSize = raiseSize;
                resetActionAfterFullRaise(participation);
            } else {
                registerShortRaise(participation);
            }
        }

        participation.goAllIn();

        pendingPlayers.remove(participation.getSeatNumber());
        raiseRights.remove(participation.getSeatNumber());
    }

    private void commitChips(
            PlayerParticipation participation,
            long amount
    ) {
        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Committed amount must be greater than zero"
            );
        }

        Seat seat = getSeat(participation);

        if (amount > seat.getStack()) {
            throw new IllegalArgumentException(
                    "Committed amount exceeds player's stack"
            );
        }

        long newContribution = Math.addExact(
                getContribution(participation),
                amount
        );

        // Validate pot arithmetic before changing the stack.
        Math.addExact(getTotalPot(), amount);

        seat.removeChips(amount);

        streetContributions.put(
                participation.getSeatNumber(),
                newContribution
        );
    }

    private long getMaximumRaiseAmount(long callAmount) {
        if (structure == BettingStructure.NO_LIMIT) {
            return Long.MAX_VALUE;
        }

        if (structure == BettingStructure.FIXED_LIMIT) {
            return Math.addExact(
                    callAmount,
                    lastFullRaiseSize
            );
        }

        // Pot-limit:
        // maximum additional commitment = call + (pot after call).
        long potAfterCall = Math.addExact(
                getTotalPot(),
                callAmount
        );

        return Math.addExact(
                callAmount,
                potAfterCall
        );
    }

    /**
     * A full raise reopens the action for every other active player
     * who still has chips.
     */
    private void resetActionAfterFullRaise(
            PlayerParticipation raiser
    ) {
        int raiserSeat = raiser.getSeatNumber();

        pendingPlayers.clear();
        raiseRights.clear();

        for (PlayerParticipation participant : participantsBySeat.values()) {
            int seatNumber = participant.getSeatNumber();

            if (seatNumber == raiserSeat) {
                continue;
            }

            if (participant.isActive()
                    && getSeat(participant).getStack() > 0) {

                pendingPlayers.add(seatNumber);
                raiseRights.add(seatNumber);
            }
        }
    }

    /**
     * A short all-in does not immediately reopen raising rights.
     * Players who still need to respond are added to the pending set.
     */
    private void registerShortRaise(
            PlayerParticipation raiser
    ) {
        int raiserSeat = raiser.getSeatNumber();

        for (PlayerParticipation participant : participantsBySeat.values()) {
            int seatNumber = participant.getSeatNumber();

            if (seatNumber == raiserSeat) {
                continue;
            }

            if (participant.isActive()
                    && getSeat(participant).getStack() > 0
                    && getContribution(participant) < currentBet) {

                pendingPlayers.add(seatNumber);
            }
        }
    }

    /**
     * Multiple short all-ins can cumulatively reopen raising rights.
     *
     * A player who has already acted regains the right to raise when
     * the increase since that player's last action reaches the size
     * of a full raise.
     */
    private void refreshRaiseRightsAfterShortRaises() {
        for (PlayerParticipation participant : participantsBySeat.values()) {
            int seatNumber = participant.getSeatNumber();

            if (!participant.isActive()
                    || getSeat(participant).getStack() <= 0) {
                raiseRights.remove(seatNumber);
                continue;
            }

            Long betAtAction = betAtLastAction.get(seatNumber);

            if (betAtAction == null) {
                // Players who have not acted yet retain their raise right.
                raiseRights.add(seatNumber);
                continue;
            }

            long increaseSinceAction = currentBet - betAtAction;

            if (increaseSinceAction >= lastFullRaiseSize) {
                raiseRights.add(seatNumber);
            }
        }
    }

    private void removePlayersWhoCannotAct() {
        pendingPlayers.removeIf(seatNumber -> {
            PlayerParticipation participant =
                    participantsBySeat.get(seatNumber);

            return participant == null
                    || !participant.isActive()
                    || getSeat(participant).getStack() <= 0;
        });

        raiseRights.removeIf(seatNumber -> {
            PlayerParticipation participant =
                    participantsBySeat.get(seatNumber);

            return participant == null
                    || !participant.isActive()
                    || getSeat(participant).getStack() <= 0;
        });
    }

    private PlayerParticipation requireParticipant(
            PlayerParticipation participation
    ) {
        Objects.requireNonNull(
                participation,
                "Participant cannot be null"
        );

        PlayerParticipation registered =
                participantsBySeat.get(participation.getSeatNumber());

        if (registered == null
                || !registered.getPlayer().getId().equals(
                participation.getPlayer().getId()
        )) {
            throw new IllegalArgumentException(
                    "Player is not part of this betting round"
            );
        }

        return registered;
    }

    private Seat getSeat(PlayerParticipation participation) {
        Seat seat = seats.get(participation.getSeatNumber());

        if (seat == null) {
            throw new IllegalStateException(
                    "No seat registered for player"
            );
        }

        return seat;
    }

    public PlayerParticipation getCurrentPlayer() {
        if (pendingPlayers.isEmpty()) {
            return null;
        }

        for (int seatNumber : getSeatOrder()) {
            if (pendingPlayers.contains(seatNumber)) {
                return participantsBySeat.get(seatNumber);
            }
        }

        return null;
    }

    private List<Integer> getSeatOrder() {
        List<Integer> order = new ArrayList<>(
                participantsBySeat.keySet()
        );

        Collections.sort(order);

        int startIndex = order.indexOf(firstToActSeatNumber);

        if (startIndex < 0) {
            return order;
        }

        Collections.rotate(order, -startIndex);

        return order;
    }

    public long getAmountToCall(
            PlayerParticipation participation
    ) {
        PlayerParticipation registered = requireParticipant(participation);

        return Math.max(
                0,
                currentBet - getContribution(registered)
        );
    }

    public long getContribution(
            PlayerParticipation participation
    ) {
        PlayerParticipation registered = requireParticipant(participation);

        return streetContributions.getOrDefault(
                registered.getSeatNumber(),
                0L
        );
    }

    public long getCurrentBet() {
        return currentBet;
    }

    public long getLastFullRaiseSize() {
        return lastFullRaiseSize;
    }

    public long getTotalPot() {
        long total = initialPot;

        for (long contribution : streetContributions.values()) {
            total = Math.addExact(total, contribution);
        }

        return total;
    }

    public long getInitialPot() {
        return initialPot;
    }

    public long getMinimumBet() {
        return minimumBet;
    }

    public BettingStructure getStructure() {
        return structure;
    }

    public boolean isComplete() {
        return pendingPlayers.isEmpty();
    }

    public Map<Integer, Long> getStreetContributions() {
        return Collections.unmodifiableMap(
                new LinkedHashMap<>(streetContributions)
        );
    }

    public Set<Integer> getPendingSeatNumbers() {
        return Collections.unmodifiableSet(
                new LinkedHashSet<>(pendingPlayers)
        );
    }
}
