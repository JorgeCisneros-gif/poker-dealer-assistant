package com.pokerassistant.api.session;

import com.pokerassistant.application.session.GameSessionApplicationService;
import com.pokerassistant.domain.game.GameSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sessions")
public class GameSessionController {

    private final GameSessionApplicationService sessionService;

    public GameSessionController(GameSessionApplicationService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping
    public ResponseEntity<GameSessionResponse> create(
            @RequestBody CreateGameSessionRequest request
    ) {
        try {
            GameSession session = sessionService.create(request.toCommand());
            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(GameSessionResponse.from(session));
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    exception.getMessage(),
                    exception
            );
        }
    }

    @GetMapping("/{sessionId}")
    public GameSessionResponse find(@PathVariable UUID sessionId) {
        GameSession session = sessionService.find(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Game session not found"
                ));

        return GameSessionResponse.from(session);
    }
}
