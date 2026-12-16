package com.pokerassistant.application.port.out;

import com.pokerassistant.application.hand.HandStateSnapshot;
import java.util.Optional;
import java.util.UUID;

/** Stores versioned snapshots. A snapshot is not a lossless betting-engine checkpoint. */
public interface ActiveHandStateRepository {
    void save(UUID sessionId, HandStateSnapshot snapshot);
    Optional<HandStateSnapshot> findByGameId(UUID gameId);
    void deleteByGameId(UUID gameId);
}
