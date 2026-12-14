
package com.pokerassistant.application.port.out;

import com.pokerassistant.domain.history.HandHistory;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HandHistoryRepository {

    HandHistory save(HandHistory history);

    Optional<HandHistory> findByGameIdAndHandNumber(
            UUID gameId,
            long handNumber
    );

    List<HandHistory> findAllByGameId(UUID gameId);
}
