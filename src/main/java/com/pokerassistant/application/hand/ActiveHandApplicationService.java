package com.pokerassistant.application.hand;

import com.pokerassistant.application.session.GameSessionApplicationService;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.game.GameSession;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.table.PokerTable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.UUID;

@Service
public class ActiveHandApplicationService {

    private final ActiveHandSessionRegistry registry;
    private final GameSessionApplicationService gameSessionService;
    private final HandLifecycleService lifecycleService;
    private final HandStateSnapshotService snapshotService;

    @Autowired
    public ActiveHandApplicationService(
            ActiveHandSessionRegistry registry,
            GameSessionApplicationService gameSessionService
    ) {
        this(registry, gameSessionService, new HandLifecycleService(),
                new HandStateSnapshotService());
    }

    ActiveHandApplicationService(
            ActiveHandSessionRegistry registry,
            HandLifecycleService lifecycleService,
            HandStateSnapshotService snapshotService
    ) {
        this(registry, null, lifecycleService, snapshotService);
    }

    ActiveHandApplicationService(
            ActiveHandSessionRegistry registry,
            GameSessionApplicationService gameSessionService,
            HandLifecycleService lifecycleService,
            HandStateSnapshotService snapshotService
    ) {
        this.registry = Objects.requireNonNull(registry);
        this.gameSessionService = gameSessionService;
        this.lifecycleService = Objects.requireNonNull(lifecycleService);
        this.snapshotService = Objects.requireNonNull(snapshotService);
    }

    /**
     * Starts a hand using the persisted table aggregate. Player identities,
     * seat assignments and current stacks are never recreated from a request.
     */
    public HandStateSnapshot startHand(UUID gameSessionId) {
        Objects.requireNonNull(gameSessionId, "Game session ID cannot be null");
        if (gameSessionService == null) {
            throw new IllegalStateException(
                    "Game session persistence is not configured");
        }

        GameSession gameSession = gameSessionService.find(gameSessionId)
                .orElseThrow(() -> new java.util.NoSuchElementException(
                        "Game session not found: " + gameSessionId));

        if (!gameSession.isActive()) {
            throw new IllegalStateException("Game session is already completed");
        }

        UUID previousHandId = gameSession.getCurrentHandId();
        if (previousHandId != null && registry.find(previousHandId).isPresent()) {
            throw new IllegalStateException(
                    "The game session already has a registered active hand");
        }

        long handNumber = gameSession.nextHandNumber();
        HandLifecycleService.HandSession hand =
                lifecycleService.startHand(
                        handNumber,
                        gameSession.getTable(),
                        gameSession.getBlindStructure(),
                        gameSession.getBettingStructure(),
                        gameSession.getMinimumBet());

        gameSession.registerStartedHand(handNumber, hand.game().getId());

        // Build the response before committing. If persistence fails, the hand
        // is not registered in memory and the database remains authoritative.
        HandStateSnapshot snapshot = snapshotService.snapshot(hand);
        gameSessionService.save(gameSession);
        registry.register(hand);
        return snapshot;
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
