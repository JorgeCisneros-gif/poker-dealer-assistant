package com.pokerassistant.infrastructure.persistence.jpa;

import com.pokerassistant.domain.betting.BettingRound;
import com.pokerassistant.domain.betting.BlindStructure;
import com.pokerassistant.domain.game.GameSession;
import com.pokerassistant.domain.player.Player;
import com.pokerassistant.domain.table.PokerTable;
import org.springframework.stereotype.Component;

import java.util.Comparator;

@Component
public class GameSessionMapper {
    public GameSessionEntity toEntity(GameSession session) {
        GameSessionEntity entity = new GameSessionEntity(
                session.getId(),
                session.getTable().getId(),
                session.getStatus().name(),
                session.getTable().getCapacity(),
                session.getTable().getDealerButtonSeatNumber(),
                session.getCurrentHandNumber(),
                session.getCurrentHandId(),
                session.getBlindStructure().getSmallBlind(),
                session.getBlindStructure().getBigBlind(),
                session.getBlindStructure().getAnte(),
                session.getBettingStructure().name(),
                session.getMinimumBet()
        );

        session.getTable().getOccupiedSeats().stream()
                .sorted(Comparator.comparingInt(seat -> seat.getNumber()))
                .forEach(seat -> entity.addPlayer(new GameSessionPlayerEntity(
                        seat.getPlayer().getId(),
                        seat.getPlayer().getName(),
                        seat.getNumber(),
                        seat.getStack()
                )));
        return entity;
    }

    public GameSession toDomain(GameSessionEntity entity) {
        PokerTable table = new PokerTable(entity.getTableId(), entity.getTableCapacity());

        entity.getPlayers().stream()
                .sorted(Comparator.comparingInt(GameSessionPlayerEntity::getSeatNumber))
                .forEach(player -> table.seatPlayer(
                        player.getSeatNumber(),
                        new Player(player.getPlayerId(), player.getPlayerName()),
                        player.getStack()
                ));

        if (entity.getDealerButtonSeatNumber() != null) {
            table.setDealerButton(entity.getDealerButtonSeatNumber());
        }

        return GameSession.reconstitute(
                entity.getId(),
                table,
                new BlindStructure(entity.getSmallBlind(), entity.getBigBlind(), entity.getAnte()),
                BettingRound.BettingStructure.valueOf(entity.getBettingStructure()),
                entity.getMinimumBet(),
                entity.getCurrentHandNumber(),
                entity.getCurrentHandId(),
                GameSession.Status.valueOf(entity.getStatus())
        );
    }
}
