
package com.pokerassistant.api.history;

import com.pokerassistant.application.hand.HandHistoryPersistenceService;
import com.pokerassistant.domain.history.HandHistory;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/games/{gameId}/hands")
public class HandHistoryController {

    private final HandHistoryPersistenceService historyService;

    public HandHistoryController(
            HandHistoryPersistenceService historyService
    ) {
        this.historyService = historyService;
    }

    @GetMapping("/{handNumber}/history")
    public HandHistoryResponse findHistory(
            @PathVariable UUID gameId,
            @PathVariable long handNumber
    ) {
        HandHistory history = historyService
                .find(gameId, handNumber)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Hand history not found"
                ));

        return HandHistoryResponse.from(history);
    }

    @GetMapping("/history")
    public List<HandHistoryResponse> findAllHistories(
            @PathVariable UUID gameId
    ) {
        return historyService.findAll(gameId)
                .stream()
                .map(HandHistoryResponse::from)
                .toList();
    }
}
