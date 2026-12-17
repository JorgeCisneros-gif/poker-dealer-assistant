package com.pokerassistant.api.hand;

import com.pokerassistant.application.hand.ActiveHandApplicationService;
import com.pokerassistant.application.hand.HandStateSnapshot;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.NoSuchElementException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sessions/{sessionId}/hands")
public class ActiveHandController {

    private final ActiveHandApplicationService activeHandService;

    public ActiveHandController(ActiveHandApplicationService activeHandService) {
        this.activeHandService = activeHandService;
    }

    @PostMapping("/restore")
    public ResponseEntity<HandStateSnapshot> restore(@PathVariable UUID sessionId) {
        try {
            return ResponseEntity.ok(activeHandService.restoreHand(sessionId));
        } catch (NoSuchElementException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, exception.getMessage(), exception);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
    }

    @PostMapping
    public ResponseEntity<HandStateSnapshot> start(@PathVariable UUID sessionId) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(activeHandService.startHand(sessionId));
        } catch (NoSuchElementException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, exception.getMessage(), exception);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
    }
}
