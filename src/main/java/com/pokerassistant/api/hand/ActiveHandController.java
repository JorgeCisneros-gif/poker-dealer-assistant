package com.pokerassistant.api.hand;

import com.pokerassistant.application.hand.ActiveHandApplicationService;
import com.pokerassistant.application.hand.HandStateSnapshot;
import com.pokerassistant.domain.betting.BettingAction;
import com.pokerassistant.domain.result.HandResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.function.Supplier;

@RestController
@RequestMapping("/api/v1/sessions/{sessionId}/hands")
public class ActiveHandController {

    private final ActiveHandApplicationService activeHandService;

    public ActiveHandController(ActiveHandApplicationService activeHandService) {
        this.activeHandService = activeHandService;
    }

    @PostMapping("/restore")
    public ResponseEntity<HandStateSnapshot> restore(@PathVariable UUID sessionId) {
        return executeSnapshot(() -> activeHandService.restoreHand(sessionId));
    }

    @PostMapping
    public ResponseEntity<HandStateSnapshot> start(@PathVariable UUID sessionId) {
        return executeSnapshot(() -> activeHandService.startHand(sessionId), HttpStatus.CREATED);
    }

    @PostMapping("/actions/check")
    public ResponseEntity<HandStateSnapshot> check(
            @PathVariable UUID sessionId,
            @RequestBody PlayerActionRequest request
    ) {
        return applyAction(sessionId, request, BettingAction.CHECK);
    }

    @PostMapping("/actions/call")
    public ResponseEntity<HandStateSnapshot> call(
            @PathVariable UUID sessionId,
            @RequestBody PlayerActionRequest request
    ) {
        return applyAction(sessionId, request, BettingAction.CALL);
    }

    @PostMapping("/actions/bet")
    public ResponseEntity<HandStateSnapshot> bet(
            @PathVariable UUID sessionId,
            @RequestBody PlayerActionRequest request
    ) {
        return applyAction(sessionId, request, BettingAction.BET);
    }

    @PostMapping("/actions/raise")
    public ResponseEntity<HandStateSnapshot> raise(
            @PathVariable UUID sessionId,
            @RequestBody PlayerActionRequest request
    ) {
        return applyAction(sessionId, request, BettingAction.RAISE);
    }

    @PostMapping("/actions/fold")
    public ResponseEntity<HandStateSnapshot> fold(
            @PathVariable UUID sessionId,
            @RequestBody PlayerActionRequest request
    ) {
        return applyAction(sessionId, request, BettingAction.FOLD);
    }

    @PostMapping("/actions/all-in")
    public ResponseEntity<HandStateSnapshot> allIn(
            @PathVariable UUID sessionId,
            @RequestBody PlayerActionRequest request
    ) {
        return applyAction(sessionId, request, BettingAction.ALL_IN);
    }

    @PostMapping("/advance")
    public ResponseEntity<HandStateSnapshot> advance(
            @PathVariable UUID sessionId,
            @RequestBody AdvanceHandRequest request
    ) {
        return executeSnapshot(() -> activeHandService.advanceForSession(
                sessionId, request.communityCards()
        ));
    }

    @PostMapping("/showdown")
    public ResponseEntity<HandResult> showdown(
            @PathVariable UUID sessionId,
            @RequestBody ShowdownRequest request
    ) {
        return execute(() -> activeHandService.settleShowdownForSession(
                sessionId, request.revealedHoleCards()
        ));
    }

    /**
     * FOLD is a betting action. Settlement is a separate operation and is
     * only valid after the betting engine has completed the hand by fold.
     */
    @PostMapping("/fold/settle")
    public ResponseEntity<HandResult> settleFold(@PathVariable UUID sessionId) {
        return execute(() -> activeHandService.settleFoldForSession(sessionId));
    }

    private ResponseEntity<HandStateSnapshot> applyAction(
            UUID sessionId,
            PlayerActionRequest request,
            BettingAction action
    ) {
        return executeSnapshot(() -> activeHandService.applyBettingActionForSession(
                sessionId, request.seatNumber(), action, request.amount()
        ));
    }

    private ResponseEntity<HandStateSnapshot> executeSnapshot(
            Supplier<HandStateSnapshot> operation
    ) {
        return executeSnapshot(operation, HttpStatus.OK);
    }

    private ResponseEntity<HandStateSnapshot> executeSnapshot(
            Supplier<HandStateSnapshot> operation,
            HttpStatus successStatus
    ) {
        try {
            return ResponseEntity.status(successStatus).body(operation.get());
        } catch (NoSuchElementException exception) {
            throw notFound(exception);
        } catch (IllegalArgumentException exception) {
            throw badRequest(exception);
        } catch (IllegalStateException exception) {
            throw conflict(exception);
        }
    }

    private <T> ResponseEntity<T> execute(Supplier<T> operation) {
        try {
            return ResponseEntity.ok(operation.get());
        } catch (NoSuchElementException exception) {
            throw notFound(exception);
        } catch (IllegalArgumentException exception) {
            throw badRequest(exception);
        } catch (IllegalStateException exception) {
            throw conflict(exception);
        }
    }

    private ResponseStatusException notFound(RuntimeException exception) {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND, exception.getMessage(), exception
        );
    }

    private ResponseStatusException badRequest(RuntimeException exception) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST, exception.getMessage(), exception
        );
    }

    private ResponseStatusException conflict(RuntimeException exception) {
        return new ResponseStatusException(
                HttpStatus.CONFLICT, exception.getMessage(), exception
        );
    }
}
