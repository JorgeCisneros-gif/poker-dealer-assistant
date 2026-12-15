package com.pokerassistant.application.session;

import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.game.GameSession;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.table.PokerTable;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class GameSessionApplicationService {

    private final GameSessionRegistry registry;

    public GameSessionApplicationService(GameSessionRegistry registry) {
        this.registry = Objects.requireNonNull(registry);
    }

    public GameSession create(CreateGameSessionCommand command) {
        Objects.requireNonNull(command, "Create game session command cannot be null");

        PokerTable table = new PokerTable(command.tableCapacity());

        for (CreateGameSessionCommand.PlayerData playerData : command.players()) {
            Player player = playerData.playerId() == null
                    ? new Player(playerData.playerName())
                    : new Player(playerData.playerId(), playerData.playerName());

            table.seatPlayer(
                    playerData.seatNumber(),
                    player,
                    playerData.initialStack()
            );
        }

        table.setDealerButton(command.dealerButtonSeatNumber());
        table.validateReadyToStart();

        BlindStructure blindStructure = new BlindStructure(
                command.smallBlind(),
                command.bigBlind(),
                command.ante()
        );

        GameSession session = new GameSession(
                UUID.randomUUID(),
                table,
                blindStructure,
                command.bettingStructure(),
                command.minimumBet()
        );

        registry.register(session);
        return session;
    }

    public Optional<GameSession> find(UUID sessionId) {
        return registry.find(sessionId);
    }
}
