package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record HandStateSnapshot(
        UUID gameId,
        long handNumber,
        Game.Stage stage,
        int dealerButtonSeatNumber,
        List<Card> communityCards,
        List<PlayerHandSnapshot> players,
        List<PotSnapshot> pots,
        Map<Integer, Long> refunds,
        long totalContributions,
        long totalPotAmount,
        long totalRefundAmount,
        BettingRound.BettingStructure bettingStructure,
        long currentBet,
        long minimumBet,
        long lastFullRaiseSize,
        Set<Integer> pendingSeatNumbers,
        Long initialPot,
        Integer firstToActSeatNumber,
        Map<Integer, Long> streetContributions,
        Map<Integer, Long> betAtLastAction,
        Set<Integer> raiseRightsSeatNumbers,
        Boolean actionStarted,
        Integer smallBlindSeatNumber,
        Integer bigBlindSeatNumber,
        Integer firstToActPreFlopSeatNumber,
        Integer firstToActPostFlopSeatNumber
) {

    public HandStateSnapshot {
        Objects.requireNonNull(gameId, "Game ID cannot be null");
        Objects.requireNonNull(stage, "Game stage cannot be null");
        Objects.requireNonNull(bettingStructure, "Betting structure cannot be null");

        // Version-1 JSONB snapshots predate these checkpoint fields. Use nullable
        // record components so Jackson can deserialize absent fields, then normalize
        // them to the legacy initial-hand defaults before validation/restoration.
        initialPot = initialPot == null ? 0L : initialPot;
        firstToActSeatNumber = firstToActSeatNumber == null ? 0 : firstToActSeatNumber;
        actionStarted = Boolean.TRUE.equals(actionStarted);
        smallBlindSeatNumber = smallBlindSeatNumber == null ? 0 : smallBlindSeatNumber;
        bigBlindSeatNumber = bigBlindSeatNumber == null ? 0 : bigBlindSeatNumber;
        firstToActPreFlopSeatNumber = firstToActPreFlopSeatNumber == null
                ? 0 : firstToActPreFlopSeatNumber;
        firstToActPostFlopSeatNumber = firstToActPostFlopSeatNumber == null
                ? 0 : firstToActPostFlopSeatNumber;

        if (handNumber <= 0 || dealerButtonSeatNumber <= 0
                || firstToActSeatNumber < 0 || smallBlindSeatNumber < 0
                || bigBlindSeatNumber < 0 || firstToActPreFlopSeatNumber < 0
                || firstToActPostFlopSeatNumber < 0) {
            throw new IllegalArgumentException("Invalid hand number or seat position");
        }

        communityCards = List.copyOf(communityCards);
        players = List.copyOf(players);
        pots = List.copyOf(pots);
        refunds = immutableMap(refunds);
        pendingSeatNumbers = immutableSet(pendingSeatNumbers);
        if (streetContributions == null) {
            Map<Integer, Long> legacyStreet = new LinkedHashMap<>();
            players.forEach(player -> legacyStreet.put(
                    player.seatNumber(), player.streetContribution()));
            streetContributions = legacyStreet;
        }
        if (betAtLastAction == null) {
            betAtLastAction = Map.of();
        }
        if (raiseRightsSeatNumbers == null) {
            Set<Integer> legacyRaiseRights = new LinkedHashSet<>();
            players.stream()
                    .filter(player -> player.status()
                            == com.pokerassistant.domain.player.PlayerParticipation.Status.ACTIVE)
                    .filter(player -> player.stack() > 0)
                    .forEach(player -> legacyRaiseRights.add(player.seatNumber()));
            raiseRightsSeatNumbers = legacyRaiseRights;
        }
        streetContributions = immutableMap(streetContributions);
        betAtLastAction = immutableMap(betAtLastAction);
        raiseRightsSeatNumbers = immutableSet(raiseRightsSeatNumbers);

        if (totalContributions < 0 || totalPotAmount < 0 || totalRefundAmount < 0
                || currentBet < 0 || minimumBet <= 0 || lastFullRaiseSize <= 0
                || initialPot < 0) {
            throw new IllegalArgumentException("Snapshot amounts are invalid");
        }
    }

    /**
     * Compatibility constructor for existing tests and callers that build
     * display-only snapshots. Such snapshots are not sufficient for recovery.
     */
    public HandStateSnapshot(
            UUID gameId, long handNumber, Game.Stage stage, int dealerButtonSeatNumber,
            List<Card> communityCards, List<PlayerHandSnapshot> players, List<PotSnapshot> pots,
            Map<Integer, Long> refunds, long totalContributions, long totalPotAmount,
            long totalRefundAmount, BettingRound.BettingStructure bettingStructure,
            long currentBet, long minimumBet, long lastFullRaiseSize,
            Set<Integer> pendingSeatNumbers
    ) {
        this(gameId, handNumber, stage, dealerButtonSeatNumber, communityCards, players,
                pots, refunds, totalContributions, totalPotAmount, totalRefundAmount,
                bettingStructure, currentBet, minimumBet, lastFullRaiseSize,
                pendingSeatNumbers, 0L, dealerButtonSeatNumber, Map.of(), Map.of(),
                Set.of(), false, dealerButtonSeatNumber, dealerButtonSeatNumber,
                dealerButtonSeatNumber, dealerButtonSeatNumber);
    }

    private static Map<Integer, Long> immutableMap(Map<Integer, Long> source) {
        Objects.requireNonNull(source, "Snapshot map cannot be null");
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }

    private static Set<Integer> immutableSet(Set<Integer> source) {
        Objects.requireNonNull(source, "Snapshot set cannot be null");
        return Collections.unmodifiableSet(new LinkedHashSet<>(source));
    }

    public boolean isRestorableCheckpoint() {
        boolean completeCheckpoint = firstToActSeatNumber > 0
                && smallBlindSeatNumber > 0 && bigBlindSeatNumber > 0
                && firstToActPreFlopSeatNumber > 0
                && firstToActPostFlopSeatNumber > 0;
        boolean legacyInitialPreFlop = stage == Game.Stage.PRE_FLOP
                && firstToActSeatNumber == 0 && initialPot == 0
                && !actionStarted && betAtLastAction.isEmpty();
        return initialPot >= 0
                && streetContributions.size() == players.size()
                && (completeCheckpoint || legacyInitialPreFlop)
                && (actionStarted || betAtLastAction.isEmpty());
    }
}
