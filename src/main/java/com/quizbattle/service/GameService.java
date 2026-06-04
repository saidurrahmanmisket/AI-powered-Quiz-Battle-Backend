package com.quizbattle.service;

import com.quizbattle.model.GameRoom;
import com.quizbattle.model.RoomStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameService {

    private static final Logger log = LoggerFactory.getLogger(GameService.class);
    private static final int LOBBY_COUNTDOWN_SECONDS = 30;

    private final Map<String, GameRoom> rooms = new ConcurrentHashMap<>();
    private final SimpMessagingTemplate messagingTemplate;
    private final BattleService battleService;

    public GameService(SimpMessagingTemplate messagingTemplate,
                       @Lazy BattleService battleService) {
        this.messagingTemplate = messagingTemplate;
        this.battleService     = battleService;
        // Seed a default room so players have somewhere to go
        createRoom("Battle Arena #1", 4, false, "All", "COMPETITIVE");
        createRoom("Battle Arena #2", 4, false, "All", "COMPETITIVE");
    }

    public GameRoom createRoom(String name, int maxPlayers, boolean isPrivate, String category, String gameMode) {
        GameRoom room = new GameRoom(name, maxPlayers);
        room.setPrivate(isPrivate);
        if (isPrivate) {
            room.setLobbyCode(java.util.UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        }
        room.setCategory(category);
        room.setGameMode(gameMode);
        room.setCountdown(LOBBY_COUNTDOWN_SECONDS);
        rooms.put(room.getId(), room);
        return room;
    }

    public List<GameRoom> getAllRooms() {
        return new ArrayList<>(rooms.values());
    }

    public GameRoom getRoom(String roomId) {
        return rooms.get(roomId);
    }

    public GameRoom getRoomByCode(String code) {
        return rooms.values().stream()
                .filter(r -> code.equals(r.getLobbyCode()))
                .findFirst()
                .orElse(null);
    }

    public void joinRoom(String roomId, String username) {
        GameRoom room = rooms.get(roomId);
        if (room == null) return;
        if (room.getStatus() != RoomStatus.WAITING) return;
        if (room.getPlayers().contains(username)) return;
        if (room.getPlayers().size() >= room.getMaxPlayers()) return;
        room.getPlayers().add(username);
        broadcastRoomUpdate(room);
    }

    public void leaveRoom(String roomId, String username) {
        GameRoom room = rooms.get(roomId);
        if (room != null) {
            room.getPlayers().remove(username);
            // Reset countdown if room becomes empty
            if (room.getPlayers().isEmpty() && room.getStatus() == RoomStatus.WAITING) {
                room.setCountdown(LOBBY_COUNTDOWN_SECONDS);
            }
            broadcastRoomUpdate(room);
        }
    }

    @Scheduled(fixedRate = 1000)
    public void updateCountdowns() {
        rooms.values().forEach(room -> {
            // If room is FULL (max players), start immediately — check BEFORE decrementing
            if (room.getStatus() == RoomStatus.WAITING &&
                room.getPlayers().size() >= room.getMaxPlayers()) {
                log.info("Room {} is full — starting immediately", room.getId());
                room.setStatus(RoomStatus.STARTING);  // guard against re-entry
                battleService.prepareAndStart(room);
                scheduleRoomReset(room.getId(), room.getName());
                return; // skip countdown decrement for this tick
            }

            if (room.getStatus() == RoomStatus.WAITING && !room.getPlayers().isEmpty()) {
                int newCountdown = room.getCountdown() - 1;
                room.setCountdown(newCountdown);
                broadcastRoomUpdate(room);

                if (newCountdown <= 0) {
                    log.info("Lobby countdown expired for room {} — starting battle", room.getId());
                    room.setStatus(RoomStatus.STARTING); // guard against re-entry
                    battleService.prepareAndStart(room);
                    scheduleRoomReset(room.getId(), room.getName());
                }
            }
        });
    }

    private void scheduleRoomReset(String oldRoomId, String roomName) {
        // After 2 minutes (game + results), remove old room and create fresh one
        new Thread(() -> {
            try { Thread.sleep(120_000); } catch (InterruptedException ignored) {}
            rooms.remove(oldRoomId);
            createRoom(roomName, 4, false, "All", "COMPETITIVE");
            log.info("Room {} reset — new room created under same name", oldRoomId);
        }, "room-reset-" + oldRoomId).start();
    }

    public void broadcastRoomUpdate(GameRoom room) {
        messagingTemplate.convertAndSend("/topic/room/" + room.getId(), room);
    }
}
