package com.quizbattle.service;

import com.quizbattle.model.GameRoom;
import com.quizbattle.model.RoomStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameService {
    private final Map<String, GameRoom> rooms = new ConcurrentHashMap<>();
    private final SimpMessagingTemplate messagingTemplate;

    public GameService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
        // Initialize a default room
        createRoom("Battle Arena", 20);
    }

    public GameRoom createRoom(String name, int maxPlayers) {
        GameRoom room = new GameRoom(name, maxPlayers);
        rooms.put(room.getId(), room);
        return room;
    }

    public List<GameRoom> getAllRooms() {
        return new ArrayList<>(rooms.values());
    }

    public GameRoom getRoom(String roomId) {
        return rooms.get(roomId);
    }

    public void joinRoom(String roomId, String username) {
        GameRoom room = rooms.get(roomId);
        if (room != null && room.getPlayers().size() < room.getMaxPlayers()) {
            room.getPlayers().add(username);
            broadcastRoomUpdate(room);
        }
    }

    public void leaveRoom(String roomId, String username) {
        GameRoom room = rooms.get(roomId);
        if (room != null) {
            room.getPlayers().remove(username);
            broadcastRoomUpdate(room);
        }
    }

    @Scheduled(fixedRate = 1000)
    public void updateCountdowns() {
        rooms.values().forEach(room -> {
            if (room.getStatus() == RoomStatus.WAITING && !room.getPlayers().isEmpty()) {
                room.setCountdown(room.getCountdown() - 1);
                
                if (room.getCountdown() <= 0) {
                    // Logic for starting the game or injecting bots (Phase 4)
                    room.setStatus(RoomStatus.PLAYING);
                    // For now, just reset for demo purposes or keep as playing
                }
                broadcastRoomUpdate(room);
            }
        });
    }

    private void broadcastRoomUpdate(GameRoom room) {
        messagingTemplate.convertAndSend("/topic/room/" + room.getId(), room);
    }
}
