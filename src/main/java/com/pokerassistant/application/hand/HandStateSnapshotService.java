package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.pot.Pot;
import com.pokerassistant.domain.pot.PotManager;
import com.pokerassistant.domain.table.Seat;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class HandStateSnapshotService {

    private final PotManager potManager;

    public HandStateSnapshotService() {
        this(new PotManager());
    }

    public HandStateSnapshotService(PotManager potManager) {
        this.potManager = Objects.requireNonNull(
                potManager,
                "Pot manager cannot be null"
        );
    }

    public HandStateSnapshot snapshot(HandLifecycleService.HandSession session) {
        Objects.requireNonNull(session, "Hand session cannot be null");

        Game game = session.game();
        BettingRound bettingRound = session.currentBettingRound();
        Map<Integer, Long> contributions =
                session.contributionTracker().getContributions();

        // While the betting round is open, unmatched bets are provisional:
        // the next player may still call them. Refund only after the round closes.
        PotManager.PotCalculation calculation = potManager.calculatePots(
                contributions,
                session.participants(),
                bettingRound.isComplete()
        );

        List<PlayerHandSnapshot> players = session.participants()
                .stream()
                .sorted((first, second) -> Integer.compare(
                        first.getSeatNumber(),
                        second.getSeatNumber()
                ))
                .map(participant -> createPlayerSnapshot(
                        participant,
                        session,
                        bettingRound,
                        contributions
                ))
                .toList();

        List<PotSnapshot> pots = calculation.pots()
                .stream()
                .map(this::createPotSnapshot)
                .toList();

        return new HandStateSnapshot(
                game.getId(),
                game.getHandNumber(),
                game.getStage(),
                session.setup().positions().dealerButtonSeatNumber(),
                game.getCommunityCards(),
                players,
                pots,
                calculation.refunds(),
                session.contributionTracker().getTotalContributions(),
                calculation.getTotalPotAmount(),
                calculation.getTotalRefundAmount(),
                bettingRound.getStructure(),
                bettingRound.getCurrentBet(),
                bettingRound.getMinimumBet(),
                bettingRound.getLastFullRaiseSize(),
                bettingRound.getPendingSeatNumbers(),
                bettingRound.getInitialPot(),
                bettingRound.getFirstToActSeatNumber(),
                bettingRound.getStreetContributions(),
                bettingRound.getBetAtLastAction(),
                bettingRound.getRaiseRightsSeatNumbers(),
                bettingRound.hasActionStarted(),
                session.setup().positions().smallBlindSeatNumber(),
                session.setup().positions().bigBlindSeatNumber(),
                session.setup().positions().firstToActPreFlopSeatNumber(),
                session.setup().positions().firstToActPostFlopSeatNumber()
        );
    }

    private PlayerHandSnapshot createPlayerSnapshot(
            PlayerParticipation participant,
            HandLifecycleService.HandSession session,
            BettingRound bettingRound,
            Map<Integer, Long> contributions
    ) {
        int seatNumber = participant.getSeatNumber();
        Seat seat = session.table().getSeat(seatNumber);

        return new PlayerHandSnapshot(
                participant.getPlayer().getId(),
                participant.getPlayer().getName(),
                seatNumber,
                participant.getStatus(),
                seat.getStack(),
                contributions.getOrDefault(seatNumber, 0L),
                bettingRound.getContribution(participant),
                bettingRound.getAmountToCall(participant)
        );
    }

    private PotSnapshot createPotSnapshot(Pot pot) {
        return new PotSnapshot(
                pot.getPotNumber(),
                pot.getAmount(),
                pot.getContributorSeatNumbers(),
                pot.getEligibleSeatNumbers()
        );
    }
}
