package com.pokerassistant.application.hand;

import com.pokerassistant.application.port.out.ActiveHandStateRepository;
import com.pokerassistant.application.session.GameSessionApplicationService;
import com.pokerassistant.domain.betting.BettingAction;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.card.Card;
import com.pokerassistant.domain.player.PlayerParticipation;
import com.pokerassistant.domain.result.HandResult;
import com.pokerassistant.domain.game.GameSession;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.table.PokerTable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class ActiveHandApplicationService {

    private final ActiveHandSessionRegistry registry;
    private final GameSessionApplicationService gameSessionService;
    private final ActiveHandStateRepository activeHandStateRepository;
    private final HandLifecycleService lifecycleService;
    private final HandStateSnapshotService snapshotService;

    @Autowired
    public ActiveHandApplicationService(
            ActiveHandSessionRegistry registry,
            GameSessionApplicationService gameSessionService,
            ActiveHandStateRepository activeHandStateRepository
    ) {
        this(registry, gameSessionService, activeHandStateRepository,
                new HandLifecycleService(), new HandStateSnapshotService());
    }

    /** Compatibility constructor for isolated unit tests without snapshot persistence. */
    ActiveHandApplicationService(
            ActiveHandSessionRegistry registry,
            GameSessionApplicationService gameSessionService,
            HandLifecycleService lifecycleService,
            HandStateSnapshotService snapshotService
    ) {
        this(registry, gameSessionService, null, lifecycleService, snapshotService);
    }

    ActiveHandApplicationService(
            ActiveHandSessionRegistry registry,
            HandLifecycleService lifecycleService,
            HandStateSnapshotService snapshotService
    ) {
        this(registry, null, null, lifecycleService, snapshotService);
    }

    ActiveHandApplicationService(
            ActiveHandSessionRegistry registry,
            GameSessionApplicationService gameSessionService,
            ActiveHandStateRepository activeHandStateRepository,
            HandLifecycleService lifecycleService,
            HandStateSnapshotService snapshotService
    ) {
        this.registry = Objects.requireNonNull(registry);
        this.gameSessionService = gameSessionService;
        this.activeHandStateRepository = activeHandStateRepository;
        this.lifecycleService = Objects.requireNonNull(lifecycleService);
        this.snapshotService = Objects.requireNonNull(snapshotService);
    }

    /**
     * Starts a hand from a persisted game session. In the Spring application,
     * the session and its first durable snapshot are committed in one transaction.
     */
    @Transactional
    public HandStateSnapshot startHand(UUID gameSessionId) {
        Objects.requireNonNull(gameSessionId, "Game session ID cannot be null");
        if (gameSessionService == null) {
            throw new IllegalStateException("Game session persistence is not configured");
        }

        GameSession gameSession = gameSessionService.find(gameSessionId)
                .orElseThrow(() -> new java.util.NoSuchElementException(
                        "Game session not found: " + gameSessionId));

        if (!gameSession.isActive()) {
            throw new IllegalStateException("Game session is already completed");
        }

        UUID previousHandId = gameSession.getCurrentHandId();
        if (previousHandId != null
                && (registry.find(previousHandId).isPresent()
                || (activeHandStateRepository != null
                && activeHandStateRepository.findByGameId(previousHandId).isPresent()))) {
            throw new IllegalStateException(
                    "The game session already has a persisted active hand");
        }

        long handNumber = gameSession.nextHandNumber();
        HandLifecycleService.HandSession hand = lifecycleService.startHand(
                handNumber, gameSession.getTable(), gameSession.getBlindStructure(),
                gameSession.getBettingStructure(), gameSession.getMinimumBet());

        gameSession.registerStartedHand(handNumber, hand.game().getId());
        HandStateSnapshot snapshot = snapshotService.snapshot(hand);

        gameSessionService.save(gameSession);
        if (activeHandStateRepository != null) {
            activeHandStateRepository.save(gameSessionId, snapshot);
        }

        // Do not expose an in-memory hand until the database transaction commits.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            registry.register(gameSessionId, hand);
                        }
                    });
        } else {
            registry.register(gameSessionId, hand);
        }
        return snapshot;
    }

    /**
     * Restores the current hand after an application restart. The persisted
     * snapshot is authoritative for stacks and betting state; the session
     * supplies stable player identities and table configuration.
     */
    @Transactional
    public HandStateSnapshot restoreHand(UUID gameSessionId) {
        Objects.requireNonNull(gameSessionId, "Game session ID cannot be null");
        if (gameSessionService == null || activeHandStateRepository == null) {
            throw new IllegalStateException(
                    "Game session and active hand persistence must be configured"
            );
        }

        GameSession gameSession = gameSessionService.find(gameSessionId)
                .orElseThrow(() -> new java.util.NoSuchElementException(
                        "Game session not found: " + gameSessionId));
        UUID gameId = gameSession.getCurrentHandId();
        if (gameId == null) {
            throw new IllegalStateException("Game session has no hand to restore");
        }

        HandStateSnapshot snapshot = activeHandStateRepository.findByGameId(gameId)
                .orElseThrow(() -> new java.util.NoSuchElementException(
                        "Persisted active hand not found: " + gameId));

        if (registry.find(gameId).isPresent()) {
            return snapshot;
        }

        HandLifecycleService.HandSession restored =
                new HandSessionRestorer().restore(gameSession, snapshot);

        // Rewrite legacy version-1 initial snapshots as complete version-2
        // checkpoints once the in-memory aggregate has been reconstructed.
        HandStateSnapshot upgradedSnapshot = snapshotService.snapshot(restored);
        activeHandStateRepository.save(gameSessionId, upgradedSnapshot);

        // Persist the recovered stacks in the session aggregate as well, so
        // subsequent hands start from the exact post-restart chip counts.
        gameSessionService.save(gameSession);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            registry.register(gameSessionId, restored);
                        }
                    });
        } else {
            registry.register(gameSessionId, restored);
        }
        return upgradedSnapshot;
    }

    @Transactional
    public HandStateSnapshot applyBettingAction(
            UUID gameId, int seatNumber, BettingAction action, long amount
    ) {
        HandLifecycleService.HandSession hand = requireActiveHand(gameId);
        PlayerParticipation participant = hand.participants().stream()
                .filter(player -> player.getSeatNumber() == seatNumber)
                .findFirst()
                .orElseThrow(() -> new java.util.NoSuchElementException(
                        "Player not found at seat " + seatNumber));
        lifecycleService.applyBettingAction(hand, participant, action, amount);
        return persistCheckpoint(gameId, hand);
    }

    @Transactional
    public HandStateSnapshot advance(UUID gameId, List<Card> communityCards) {
        HandLifecycleService.HandSession hand = requireActiveHand(gameId);
        lifecycleService.advance(hand, List.copyOf(communityCards));
        return persistCheckpoint(gameId, hand);
    }

    @Transactional
    public HandResult settleShowdown(
            UUID gameId, Map<Integer, List<Card>> revealedHoleCards
    ) {
        HandLifecycleService.HandSession hand = requireActiveHand(gameId);
        HandResult result = lifecycleService.resolveAndSettle(
                hand, Map.copyOf(revealedHoleCards)
        );
        finalizeHand(gameId, hand);
        return result;
    }

    @Transactional
    public HandResult settleFold(UUID gameId) {
        HandLifecycleService.HandSession hand = requireActiveHand(gameId);
        HandResult result = lifecycleService.resolveFoldAndSettle(hand);
        finalizeHand(gameId, hand);
        return result;
    }

    private void finalizeHand(
            UUID gameId, HandLifecycleService.HandSession hand
    ) {
        if (activeHandStateRepository == null || gameSessionService == null) {
            throw new IllegalStateException("Active hand persistence is not configured");
        }
        UUID sessionId = registry.findSessionId(gameId).orElseThrow(() ->
                new IllegalStateException("Active hand has no persisted session association"));
        GameSession gameSession = gameSessionService.find(sessionId)
                .orElseThrow(() -> new java.util.NoSuchElementException(
                        "Game session not found: " + sessionId));

        for (PlayerParticipation participant : hand.participants()) {
            long stack = hand.table().getSeat(participant.getSeatNumber()).getStack();
            gameSession.getTable().getSeat(participant.getSeatNumber()).restoreStack(stack);
        }

        long playersWithChips = gameSession.getTable().getOccupiedSeats().stream()
                .filter(seat -> seat.getStack() > 0)
                .count();
        if (playersWithChips >= 2) {
            gameSession.advanceDealerButton();
        } else {
            gameSession.complete();
        }

        gameSessionService.save(gameSession);
        activeHandStateRepository.deleteByGameId(gameId);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            registry.remove(gameId);
                        }
                    });
        } else {
            registry.remove(gameId);
        }
    }

    /**
     * Session-oriented entry point used by the REST API. The session ID is
     * resolved to its current hand ID before applying the requested action.
     */
    @Transactional
    public HandStateSnapshot applyBettingActionForSession(
            UUID sessionId, int seatNumber, BettingAction action, long amount
    ) {
        UUID gameId = requireCurrentGameId(sessionId);
        return applyBettingAction(gameId, seatNumber, action, amount);
    }

    @Transactional
    public HandStateSnapshot advanceForSession(
            UUID sessionId, List<Card> communityCards
    ) {
        UUID gameId = requireCurrentGameId(sessionId);
        return advance(gameId, communityCards);
    }

    @Transactional
    public HandResult settleShowdownForSession(
            UUID sessionId, Map<Integer, List<Card>> revealedHoleCards
    ) {
        UUID gameId = requireCurrentGameId(sessionId);
        return settleShowdown(gameId, revealedHoleCards);
    }

    @Transactional
    public HandResult settleFoldForSession(UUID sessionId) {
        UUID gameId = requireCurrentGameId(sessionId);
        return settleFold(gameId);
    }

    private UUID requireCurrentGameId(UUID sessionId) {
        Objects.requireNonNull(sessionId, "Session ID cannot be null");
        if (gameSessionService == null) {
            throw new IllegalStateException("Game session persistence is not configured");
        }

        GameSession gameSession = gameSessionService.find(sessionId)
                .orElseThrow(() -> new java.util.NoSuchElementException(
                        "Game session not found: " + sessionId));

        UUID gameId = gameSession.getCurrentHandId();
        if (gameId == null) {
            throw new IllegalStateException("Game session has no active hand");
        }
        return gameId;
    }

    private HandLifecycleService.HandSession requireActiveHand(UUID gameId) {
        Objects.requireNonNull(gameId, "Game ID cannot be null");
        return registry.find(gameId).orElseThrow(() ->
                new IllegalStateException(
                        "Active hand is not loaded. Restore the hand before applying actions."
                ));
    }

    private HandStateSnapshot persistCheckpoint(
            UUID gameId, HandLifecycleService.HandSession hand
    ) {
        if (activeHandStateRepository == null || gameSessionService == null) {
            throw new IllegalStateException("Active hand persistence is not configured");
        }
        UUID sessionId = registry.findSessionId(gameId).orElseThrow(() ->
                new IllegalStateException("Active hand has no persisted session association"));

        HandStateSnapshot snapshot = snapshotService.snapshot(hand);
        activeHandStateRepository.save(sessionId, snapshot);

        GameSession gameSession = gameSessionService.find(sessionId)
                .orElseThrow(() -> new java.util.NoSuchElementException(
                        "Game session not found: " + sessionId));
        for (PlayerParticipation participant : hand.participants()) {
            long stack = hand.table().getSeat(participant.getSeatNumber()).getStack();
            gameSession.getTable().getSeat(participant.getSeatNumber()).restoreStack(stack);
        }
        gameSessionService.save(gameSession);
        return snapshot;
    }

    public Optional<HandStateSnapshot> findPersistedSnapshot(UUID gameId) {
        if (activeHandStateRepository == null) {
            throw new IllegalStateException("Active hand snapshot persistence is not configured");
        }
        return activeHandStateRepository.findByGameId(gameId);
    }

    /**
     * Legacy isolated entry point retained for existing unit-level scenarios.
     * Production/API flows must start hands from a persisted GameSession ID.
     */
    @Deprecated
    HandStateSnapshot startHand(StartHandCommand command) {
        Objects.requireNonNull(command, "Start hand command cannot be null");

        PokerTable table = new PokerTable(command.tableCapacity());
        for (StartHandCommand.PlayerAtSeat playerData : command.players()) {
            Player player = playerData.playerId() == null
                    ? new Player(playerData.playerName())
                    : new Player(playerData.playerId(), playerData.playerName());
            table.seatPlayer(playerData.seatNumber(), player, playerData.initialStack());
        }

        table.setDealerButton(command.dealerButtonSeatNumber());
        BlindStructure blindStructure = new BlindStructure(
                command.smallBlind(), command.bigBlind(), command.ante());

        HandLifecycleService.HandSession session = lifecycleService.startHand(
                command.handNumber(), table, blindStructure,
                command.bettingStructure(), command.minimumBet());

        HandStateSnapshot snapshot = snapshotService.snapshot(session);
        registry.register(session);
        return snapshot;
    }
}
