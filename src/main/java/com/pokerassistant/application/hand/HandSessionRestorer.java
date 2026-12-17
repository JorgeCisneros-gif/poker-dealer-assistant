package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.game.GameSession;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.table.PokerTable;
import com.pokerassistant.domain.table.Seat;
import com.pokerassistant.domain.table.TablePositionCalculator;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Reconstitutes the in-memory hand aggregate from a persisted session and a
 * lossless betting checkpoint. It deliberately rejects older display-only
 * snapshots instead of silently guessing betting state.
 */
public class HandSessionRestorer {

    private int firstToActSeatNumber(
            HandStateSnapshot snapshot,
            List<PlayerParticipation> participants
    ) {
        if (snapshot.firstToActSeatNumber() > 0) {
            return snapshot.firstToActSeatNumber();
        }
        return positions(snapshot, participants).firstToActPreFlopSeatNumber();
    }

    private TablePositionCalculator.Positions positions(
            HandStateSnapshot snapshot,
            List<PlayerParticipation> participants
    ) {
        if (snapshot.smallBlindSeatNumber() > 0
                && snapshot.bigBlindSeatNumber() > 0
                && snapshot.firstToActPreFlopSeatNumber() > 0
                && snapshot.firstToActPostFlopSeatNumber() > 0) {
            return new TablePositionCalculator.Positions(
                    snapshot.dealerButtonSeatNumber(),
                    snapshot.smallBlindSeatNumber(),
                    snapshot.bigBlindSeatNumber(),
                    snapshot.firstToActPreFlopSeatNumber(),
                    snapshot.firstToActPostFlopSeatNumber()
            );
        }

        List<Integer> seats = participants.stream()
                .map(PlayerParticipation::getSeatNumber)
                .sorted()
                .toList();
        int button = snapshot.dealerButtonSeatNumber();
        if (!seats.contains(button) || seats.size() < 2) {
            throw new IllegalStateException(
                    "Cannot infer table positions from the legacy snapshot"
            );
        }

        int smallBlind;
        int bigBlind;
        int firstPreFlop;
        int firstPostFlop;
        if (seats.size() == 2) {
            smallBlind = button;
            bigBlind = nextOccupiedSeat(seats, smallBlind);
            firstPreFlop = smallBlind;
            firstPostFlop = bigBlind;
        } else {
            smallBlind = nextOccupiedSeat(seats, button);
            bigBlind = nextOccupiedSeat(seats, smallBlind);
            firstPreFlop = nextOccupiedSeat(seats, bigBlind);
            firstPostFlop = smallBlind;
        }
        return new TablePositionCalculator.Positions(
                button, smallBlind, bigBlind, firstPreFlop, firstPostFlop
        );
    }

    private int nextOccupiedSeat(List<Integer> seats, int currentSeat) {
        return seats.stream()
                .filter(seat -> seat > currentSeat)
                .findFirst()
                .orElse(seats.get(0));
    }

    public HandLifecycleService.HandSession restore(
            GameSession gameSession,
            HandStateSnapshot snapshot
    ) {
        Objects.requireNonNull(gameSession, "Game session cannot be null");
        Objects.requireNonNull(snapshot, "Hand snapshot cannot be null");

        UUID expectedGameId = gameSession.getCurrentHandId();
        if (expectedGameId == null || !expectedGameId.equals(snapshot.gameId())
                || gameSession.getCurrentHandNumber() != snapshot.handNumber()) {
            throw new IllegalStateException(
                    "Snapshot does not belong to the current hand of this session"
            );
        }
        if (!snapshot.isRestorableCheckpoint()) {
            throw new IllegalStateException(
                    "Snapshot does not contain a complete betting checkpoint"
            );
        }

        PokerTable table = gameSession.getTable();
        if (!Objects.equals(table.getDealerButtonSeatNumber(),
                snapshot.dealerButtonSeatNumber())) {
            throw new IllegalStateException("Dealer button does not match the snapshot");
        }

        Map<Integer, PlayerHandSnapshot> playersBySeat = new LinkedHashMap<>();
        for (PlayerHandSnapshot playerSnapshot : snapshot.players()) {
            if (playersBySeat.putIfAbsent(playerSnapshot.seatNumber(), playerSnapshot) != null) {
                throw new IllegalStateException("Duplicate player seat in snapshot");
            }
        }

        List<PlayerParticipation> participants = snapshot.players().stream()
                .sorted((a, b) -> Integer.compare(a.seatNumber(), b.seatNumber()))
                .map(playerSnapshot -> {
                    Seat seat = table.getSeat(playerSnapshot.seatNumber());
                    if (!seat.isOccupied()
                            || !seat.getPlayer().getId().equals(playerSnapshot.playerId())) {
                        throw new IllegalStateException(
                                "Persisted player identity does not match seat "
                                        + playerSnapshot.seatNumber()
                        );
                    }
                    if (!seat.getPlayer().getName().equals(playerSnapshot.playerName())) {
                        throw new IllegalStateException(
                                "Persisted player name does not match seat "
                                        + playerSnapshot.seatNumber()
                        );
                    }
                    seat.restoreStack(playerSnapshot.stack());
                    return PlayerParticipation.reconstitute(
                            seat.getPlayer(),
                            playerSnapshot.seatNumber(),
                            playerSnapshot.status()
                    );
                })
                .toList();

        if (playersBySeat.size() != participants.size()) {
            throw new IllegalStateException("Snapshot player set is inconsistent");
        }

        Game game = Game.reconstitute(
                snapshot.gameId(),
                snapshot.handNumber(),
                snapshot.stage(),
                snapshot.communityCards(),
                participants
        );

        Map<Integer, Seat> seatsByNumber = new LinkedHashMap<>();
        participants.forEach(participant ->
                seatsByNumber.put(
                        participant.getSeatNumber(),
                        table.getSeat(participant.getSeatNumber())
                )
        );

        BettingRound round = BettingRound.reconstitute(
                participants,
                seatsByNumber,
                snapshot.bettingStructure(),
                snapshot.minimumBet(),
                snapshot.initialPot(),
                firstToActSeatNumber(snapshot, participants),
                snapshot.currentBet(),
                snapshot.lastFullRaiseSize(),
                snapshot.streetContributions(),
                snapshot.betAtLastAction(),
                snapshot.pendingSeatNumbers(),
                snapshot.raiseRightsSeatNumbers(),
                snapshot.actionStarted()
        );

        long currentStreetTotal = snapshot.streetContributions().values().stream()
                .mapToLong(Long::longValue)
                .reduce(0L, Math::addExact);
        long reconstructedTotal = Math.addExact(snapshot.initialPot(), currentStreetTotal);
        if (reconstructedTotal != snapshot.totalContributions()) {
            throw new IllegalStateException(
                    "Initial pot and current street contributions do not match total contributions"
            );
        }

        Map<Integer, Long> cumulativeContributions = new LinkedHashMap<>();
        snapshot.players().forEach(player ->
                cumulativeContributions.put(
                        player.seatNumber(),
                        player.totalContribution()
                )
        );
        long calculatedTotal = cumulativeContributions.values().stream()
                .mapToLong(Long::longValue).reduce(0L, Math::addExact);
        if (calculatedTotal != snapshot.totalContributions()) {
            throw new IllegalStateException(
                    "Player contributions do not match the snapshot total"
            );
        }

        HandContributionTracker tracker =
                HandContributionTracker.reconstitute(cumulativeContributions);

        TablePositionCalculator.Positions positions = positions(snapshot, participants);

        HandSetupService.HandSetup setup = new HandSetupService.HandSetup(
                game, round, positions, participants
        );

        BettingStreetManager manager = new BettingStreetManager(
                setup,
                table,
                snapshot.bettingStructure(),
                snapshot.minimumBet(),
                tracker,
                cumulativeContributions
        );

        for (PlayerHandSnapshot player : snapshot.players()) {
            long restoredStreetContribution =
                    snapshot.streetContributions().getOrDefault(player.seatNumber(), 0L);
            if (restoredStreetContribution != player.streetContribution()) {
                throw new IllegalStateException(
                        "Player street contribution does not match betting checkpoint"
                );
            }
        }

        return new HandLifecycleService.HandSession(
                setup, manager, table, tracker
        );
    }
}
