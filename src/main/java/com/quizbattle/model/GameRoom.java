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
        this.name       = name;
        this.maxPlayers = maxPlayers;
    }

    public String getId()                  { return id; }
    public String getRoomId()              { return id; } // alias for BattleService
    public void setId(String id)           { this.id = id; }
    public String getName()                { return name; }
    public void setName(String name)       { this.name = name; }
    public List<String> getPlayers()       { return players; }
    public void setPlayers(List<String> p) { this.players = p; }
    public int getMaxPlayers()             { return maxPlayers; }
    public void setMaxPlayers(int mp)      { this.maxPlayers = mp; }
    public int getCountdown()              { return countdown; }
    public void setCountdown(int c)        { this.countdown = c; }
    public RoomStatus getStatus()          { return status; }
    public void setStatus(RoomStatus s)    { this.status = s; }

    private boolean isPrivate;
    private String lobbyCode;
    private String category = "All";
    private String gameMode = "COMPETITIVE";

    public boolean isPrivate()             { return isPrivate; }
    public void setPrivate(boolean p)      { this.isPrivate = p; }
    public String getLobbyCode()           { return lobbyCode; }
    public void setLobbyCode(String code)  { this.lobbyCode = code; }
    public String getCategory()            { return category; }
    public void setCategory(String cat)    { this.category = cat; }
    public String getGameMode()            { return gameMode; }
    public void setGameMode(String mode)   { this.gameMode = mode; }
}
