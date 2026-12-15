
package com.pokerassistant.application.hand;

import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.table.PokerTable;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class ActiveHandApplicationService {

    private final ActiveHandSessionRegistry registry;
    private final HandLifecycleService lifecycleService;
    private final HandStateSnapshotService snapshotService;

    @Autowired
    public ActiveHandApplicationService(
            ActiveHandSessionRegistry registry
    ) {
        this(
                registry,
                new HandLifecycleService(),
                new HandStateSnapshotService()
        );
    }

    ActiveHandApplicationService(
            ActiveHandSessionRegistry registry,
            HandLifecycleService lifecycleService,
            HandStateSnapshotService snapshotService
    ) {
        this.registry = Objects.requireNonNull(registry);
        this.lifecycleService = Objects.requireNonNull(lifecycleService);
        this.snapshotService = Objects.requireNonNull(snapshotService);
    }

    public HandStateSnapshot startHand(StartHandCommand command) {
        Objects.requireNonNull(
                command,
                "Start hand command cannot be null"
        );

        PokerTable table = new PokerTable(command.tableCapacity());

        for (StartHandCommand.PlayerAtSeat playerData : command.players()) {

            Player player = playerData.playerId() == null
                    ? new Player(playerData.playerName())
                    : new Player(
                    playerData.playerId(),
                    playerData.playerName()
            );

            table.seatPlayer(
                    playerData.seatNumber(),
                    player,
                    playerData.initialStack()
            );
        }

        table.setDealerButton(command.dealerButtonSeatNumber());

        BlindStructure blindStructure = new BlindStructure(
                command.smallBlind(),
                command.bigBlind(),
                command.ante()
        );

        HandLifecycleService.HandSession session =
                lifecycleService.startHand(
                        command.handNumber(),
                        table,
                        blindStructure,
                        command.bettingStructure(),
                        command.minimumBet()
                );

        HandStateSnapshot snapshot = snapshotService.snapshot(session);

        registry.register(session);

        return snapshot;
    }
}
