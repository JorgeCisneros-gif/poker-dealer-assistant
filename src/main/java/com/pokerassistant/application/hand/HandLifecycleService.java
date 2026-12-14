
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BettingAction;
import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.game.Game;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.pot.PotManager;
import com.pokerassistant.domain.result.HandResult;
import com.pokerassistant.domain.table.PokerTable;
import com.pokerassistant.domain.table.Seat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class HandLifecycleService {

    private final HandSetupService handSetupService;
    private final HandProgressionService progressionService;
    private final HandRunoutService runoutService;
    private final ShowdownService showdownService;
    private final HandSettlementService settlementService;
    private final PotManager potManager;
    private final FoldSettlementService foldSettlementService;
    private final HandIntegrityValidator integrityValidator;

    public HandLifecycleService() {
        this(
                new HandSetupService(),
                new HandProgressionService(),
                new HandRunoutService(),
                new ShowdownService(),
                new HandSettlementService(),
                new PotManager(),
                new FoldSettlementService(),
                new HandIntegrityValidator()
        );
    }

    public HandLifecycleService(
            HandSetupService handSetupService,
            HandProgressionService progressionService,
            HandRunoutService runoutService,
            ShowdownService showdownService,
            HandSettlementService settlementService,
            PotManager potManager
    ) {
        this(
                handSetupService,
                progressionService,
                runoutService,
                showdownService,
                settlementService,
                potManager,
                new FoldSettlementService(),
                new HandIntegrityValidator()
        );
    }

    public HandLifecycleService(
            HandSetupService handSetupService,
            HandProgressionService progressionService,
            HandRunoutService runoutService,
            ShowdownService showdownService,
            HandSettlementService settlementService,
            PotManager potManager,
            FoldSettlementService foldSettlementService
    ) {
        this(
                handSetupService,
                progressionService,
                runoutService,
                showdownService,
                settlementService,
                potManager,
                foldSettlementService,
                new HandIntegrityValidator()
        );
    }

    public HandLifecycleService(
            HandSetupService handSetupService,
            HandProgressionService progressionService,
            HandRunoutService runoutService,
            ShowdownService showdownService,
            HandSettlementService settlementService,
            PotManager potManager,
            FoldSettlementService foldSettlementService,
            HandIntegrityValidator integrityValidator
    ) {
        this.handSetupService = Objects.requireNonNull(handSetupService);
        this.progressionService = Objects.requireNonNull(progressionService);
        this.runoutService = Objects.requireNonNull(runoutService);
        this.showdownService = Objects.requireNonNull(showdownService);
        this.settlementService = Objects.requireNonNull(settlementService);
        this.potManager = Objects.requireNonNull(potManager);
        this.foldSettlementService = Objects.requireNonNull(foldSettlementService);
        this.integrityValidator = Objects.requireNonNull(integrityValidator);
    }

    public record HandSession(
            HandSetupService.HandSetup setup,
            BettingStreetManager bettingManager,
            PokerTable table,
            HandContributionTracker contributionTracker
    ) {
        public HandSession {
            Objects.requireNonNull(setup);
            Objects.requireNonNull(bettingManager);
            Objects.requireNonNull(table);
            Objects.requireNonNull(contributionTracker);
        }

        public Game game() {
            return setup.game();
        }

        public BettingRound currentBettingRound() {
            return bettingManager.getCurrentRound();
        }

        public List<PlayerParticipation> participants() {
            return setup.participants();
        }
    }

    public HandSession startHand(
            long handNumber,
            PokerTable table,
            BlindStructure blindStructure,
            BettingRound.BettingStructure bettingStructure,
            long minimumBet
    ) {
        Objects.requireNonNull(table, "Table cannot be null");

        HandSetupService.HandSetup setup =
                handSetupService.prepareHand(
                        handNumber,
                        table,
                        blindStructure,
                        bettingStructure
                );

        HandContributionTracker tracker =
                new HandContributionTracker();

        BettingStreetManager bettingManager =
                new BettingStreetManager(
                        setup,
                        table,
                        bettingStructure,
                        minimumBet,
                        tracker
                );

        return new HandSession(
                setup,
                bettingManager,
                table,
                tracker
        );
    }

    public void applyBettingAction(
            HandSession session,
            PlayerParticipation participant,
            BettingAction action,
            long amount
    ) {
        requireSession(session);

        if (session.game().getStage() == Game.Stage.SHOWDOWN
                || session.game().getStage() == Game.Stage.COMPLETED) {
            throw new IllegalStateException(
                    "Cannot apply betting actions after the hand has ended"
            );
        }

        session.bettingManager().applyAction(
                participant,
                action,
                amount
        );
    }

    public Game.Stage advance(
            HandSession session,
            List<Card> communityCards
    ) {
        requireSession(session);

        if (!session.bettingManager().isCurrentRoundComplete()) {
            throw new IllegalStateException(
                    "Betting round must be complete before advancing"
            );
        }

        long remainingPlayers = session.participants()
                .stream()
                .filter(participant -> !participant.hasFolded())
                .count();

        if (remainingPlayers == 1) {
            return progressionService.advance(
                    session.game(),
                    session.currentBettingRound(),
                    communityCards
            );
        }

        if (session.bettingManager().hasEnoughPlayersToContinueBetting()) {
            Game.Stage stage = progressionService.advance(
                    session.game(),
                    session.currentBettingRound(),
                    communityCards
            );

            if (stage == Game.Stage.FLOP
                    || stage == Game.Stage.TURN
                    || stage == Game.Stage.RIVER) {
                session.bettingManager().startNextStreet();
            }

            return stage;
        }

        return runoutService.completeRunout(
                session.game(),
                session.currentBettingRound(),
                communityCards
        );
    }

    public HandResult resolveAndSettle(
            HandSession session,
            Map<Integer, List<Card>> revealedHoleCards
    ) {
        requireSession(session);

        if (session.game().getStage() != Game.Stage.SHOWDOWN) {
            throw new IllegalStateException(
                    "Hand must reach SHOWDOWN before settlement"
            );
        }

        Map<Integer, Long> contributions =
                session.contributionTracker().getContributions();

        PotManager.PotCalculation potCalculation =
                potManager.calculatePots(
                        contributions,
                        session.participants()
                );

        // Validate the hand before evaluating cards or distributing chips.
        integrityValidator.validateForShowdown(
                session.game(),
                contributions,
                potCalculation
        );

        HandResult result = showdownService.resolve(
                session.game(),
                potCalculation,
                revealedHoleCards,
                session.setup().positions().dealerButtonSeatNumber()
        );

        Map<Integer, Seat> seatsByNumber = new HashMap<>();

        session.participants().forEach(participant ->
                seatsByNumber.put(
                        participant.getSeatNumber(),
                        session.table().getSeat(participant.getSeatNumber())
                )
        );

        settlementService.settle(result, seatsByNumber);
        session.game().completeShowdown();

        return result;
    }

    public HandResult resolveFoldAndSettle(HandSession session) {
        requireSession(session);

        if (session.game().getStage() != Game.Stage.COMPLETED) {
            throw new IllegalStateException(
                    "Hand must be completed by fold before settlement"
            );
        }

        Map<Integer, Long> contributions =
                session.contributionTracker().getContributions();

        PotManager.PotCalculation potCalculation =
                potManager.calculatePots(
                        contributions,
                        session.participants()
                );

        // Validate the hand before paying the remaining player.
        integrityValidator.validateForFold(
                session.game(),
                contributions,
                potCalculation
        );

        HandResult result = foldSettlementService.resolve(
                session.game(),
                potCalculation
        );

        Map<Integer, Seat> seatsByNumber = new HashMap<>();

        session.participants().forEach(participant ->
                seatsByNumber.put(
                        participant.getSeatNumber(),
                        session.table().getSeat(participant.getSeatNumber())
                )
        );

        settlementService.settle(result, seatsByNumber);

        return result;
    }

    private void requireSession(HandSession session) {
        Objects.requireNonNull(
                session,
                "Hand session cannot be null"
        );
    }
}
