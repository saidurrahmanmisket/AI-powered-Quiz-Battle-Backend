package com.quizbattle.model;

import java.util.ArrayList;
import java.util.List;

public class GameRoom {
    private String id;
    private String name;
    private List<String> players = new ArrayList<>();
    private int maxPlayers;
    private int countdown = 30;
    private RoomStatus status = RoomStatus.WAITING;

    public GameRoom() {
        this.id = java.util.UUID.randomUUID().toString();
    }

    public GameRoom(String name, int maxPlayers) {
        this();
        this.name = name;
        this.maxPlayers = maxPlayers;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public List<String> getPlayers() { return players; }
    public void setPlayers(List<String> players) { this.players = players; }
    public int getMaxPlayers() { return maxPlayers; }
    public void setMaxPlayers(int maxPlayers) { this.maxPlayers = maxPlayers; }
    public int getCountdown() { return countdown; }
    public void setCountdown(int countdown) { this.countdown = countdown; }
    public RoomStatus getStatus() { return status; }
    public void setStatus(RoomStatus status) { this.status = status; }
}
