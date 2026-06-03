package com.quizbattle.controller;

import com.quizbattle.model.GameRoom;
import com.quizbattle.service.GameService;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/game")
public class GameController {
    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping("/rooms")
    public ResponseEntity<List<GameRoom>> getRooms() {
        return ResponseEntity.ok(gameService.getAllRooms());
    }

    @PostMapping("/rooms")
    public ResponseEntity<GameRoom> createRoom(@RequestParam String name, @RequestParam(defaultValue = "20") int maxPlayers) {
        return ResponseEntity.ok(gameService.createRoom(name, maxPlayers));
    }

    // WebSocket mappings
    // Clients send to /app/room/{roomId}/join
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
}
