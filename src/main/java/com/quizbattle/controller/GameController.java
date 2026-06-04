package com.quizbattle.controller;

import com.quizbattle.dto.AnswerSubmitDto;
import com.quizbattle.model.GameRoom;
import com.quizbattle.service.BattleService;
import com.quizbattle.service.GameService;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/game")
public class GameController {

    private final GameService gameService;
    private final BattleService battleService;

    public GameController(GameService gameService, BattleService battleService) {
        this.gameService   = gameService;
        this.battleService = battleService;
    }

    @GetMapping("/rooms")
    public ResponseEntity<List<GameRoom>> getRooms() {
        return ResponseEntity.ok(gameService.getAllRooms());
    }

    @PostMapping("/rooms")
    public ResponseEntity<GameRoom> createRoom(
            @RequestParam String name,
            @RequestParam(defaultValue = "4") int maxPlayers) {
        return ResponseEntity.ok(gameService.createRoom(name, maxPlayers));
    }

    @GetMapping("/rooms/{roomId}")
    public ResponseEntity<?> getRoom(@PathVariable String roomId) {
        GameRoom room = gameService.getRoom(roomId);
        if (room == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(room);
    }

    @GetMapping("/rooms/{roomId}/status")
    public ResponseEntity<Map<String, Object>> getRoomStatus(@PathVariable String roomId) {
        GameRoom room = gameService.getRoom(roomId);
        if (room == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(Map.of(
            "status",       room.getStatus(),
            "playerCount",  room.getPlayers().size(),
            "gameActive",   battleService.isGameActive(roomId)
        ));
    }

    @GetMapping("/rooms/{roomId}/state")
    public ResponseEntity<Map<String, Object>> getGameState(@PathVariable String roomId) {
        GameRoom room = gameService.getRoom(roomId);
        if (room == null) return ResponseEntity.notFound().build();
        Map<String, Object> state = battleService.getGameSnapshot(roomId, room);
        return ResponseEntity.ok(state);
    }

    /* ---- WebSocket message handlers ---- */

    @MessageMapping("/room/{roomId}/join")
    public void joinRoom(@DestinationVariable String roomId, Principal principal) {
        if (principal != null) {
            gameService.joinRoom(roomId, principal.getName());
        }
    }

    @MessageMapping("/room/{roomId}/leave")
    public void leaveRoom(@DestinationVariable String roomId, Principal principal) {
        if (principal != null) {
            gameService.leaveRoom(roomId, principal.getName());
        }
    }

    /** Client submits answer during the battle phase */
    @MessageMapping("/room/{roomId}/answer")
    public void submitAnswer(@DestinationVariable String roomId,
                             @Payload AnswerSubmitDto answer,
                             Principal principal) {
        if (principal != null) {
            battleService.submitAnswer(roomId, principal.getName(), answer);
        }
    }
}
