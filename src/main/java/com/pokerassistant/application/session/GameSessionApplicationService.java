package com.pokerassistant.application.session;

import com.pokerassistant.application.port.out.GameSessionRepository;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.game.GameSession;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.table.PokerTable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class GameSessionApplicationService {
    private final GameSessionRegistry registry;
    private final GameSessionRepository repository;

    @Autowired
    public GameSessionApplicationService(GameSessionRegistry registry, GameSessionRepository repository) {
        this.registry = Objects.requireNonNull(registry);
        this.repository = Objects.requireNonNull(repository);
    }

    /** Constructor retained for isolated domain/application unit tests. */
    public GameSessionApplicationService(GameSessionRegistry registry) {
        this.registry = Objects.requireNonNull(registry);
        this.repository = null;
    }

    public GameSession create(CreateGameSessionCommand command) {
        Objects.requireNonNull(command, "Create game session command cannot be null");
        PokerTable table = new PokerTable(command.tableCapacity());

        for (CreateGameSessionCommand.PlayerData playerData : command.players()) {
            Player player = playerData.playerId() == null
                    ? new Player(playerData.playerName())
                    : new Player(playerData.playerId(), playerData.playerName());
            table.seatPlayer(playerData.seatNumber(), player, playerData.initialStack());
        }

        table.setDealerButton(command.dealerButtonSeatNumber());
        table.validateReadyToStart();

        BlindStructure blindStructure = new BlindStructure(
                command.smallBlind(), command.bigBlind(), command.ante());

        GameSession session = new GameSession(
                UUID.randomUUID(), table, blindStructure,
                command.bettingStructure(), command.minimumBet());

        GameSession saved = repository == null ? session : repository.save(session);
        registry.register(saved);
        return saved;
    }

    public Optional<GameSession> find(UUID sessionId) {
        Objects.requireNonNull(sessionId, "Session ID cannot be null");
        if (repository != null) {
            Optional<GameSession> persisted = repository.findById(sessionId);
            if (persisted.isPresent()) return persisted;
        }
        return registry.find(sessionId);
    }

    /** Persists mutations to stacks, dealer position, hand number or session status. */
    public GameSession save(GameSession session) {
        Objects.requireNonNull(session, "Game session cannot be null");
        return repository == null ? session : repository.save(session);
    }
}
