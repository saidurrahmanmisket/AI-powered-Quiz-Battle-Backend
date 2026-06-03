package com.quizbattle.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "match_history")
public class MatchHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String roomId;

    @Column(nullable = false)
    private LocalDateTime startTime;

    private LocalDateTime endTime;

    /** null = draw / everyone eliminated */
    private String winnerUsername;

    private int totalRounds;

    @OneToMany(mappedBy = "matchHistory", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PlayerScore> scores = new ArrayList<>();

    public MatchHistory() {}

    public MatchHistory(String roomId, LocalDateTime startTime) {
        this.roomId = roomId;
        this.startTime = startTime;
    }

    public Long getId() { return id; }
    public String getRoomId() { return roomId; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public String getWinnerUsername() { return winnerUsername; }
    public void setWinnerUsername(String w) { this.winnerUsername = w; }
    public int getTotalRounds() { return totalRounds; }
    public void setTotalRounds(int r) { this.totalRounds = r; }
    public List<PlayerScore> getScores() { return scores; }
    public void addScore(PlayerScore s) { scores.add(s); s.setMatchHistory(this); }
}
