package com.quizbattle.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "player_scores")
public class PlayerScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id")
    private MatchHistory matchHistory;

    @Column(nullable = false)
    private String username;

    /** null for guests and bots */
    private Long userId;

    private int score;
    private int rank;
    private boolean eliminated;
    private int eliminatedRound;
    private boolean isBot;
    private boolean isGuest;

    public PlayerScore() {}

    public Long getId() { return id; }
    public MatchHistory getMatchHistory() { return matchHistory; }
    public void setMatchHistory(MatchHistory m) { this.matchHistory = m; }
    public String getUsername() { return username; }
    public void setUsername(String u) { this.username = u; }
    public Long getUserId() { return userId; }
    public void setUserId(Long u) { this.userId = u; }
    public int getScore() { return score; }
    public void setScore(int s) { this.score = s; }
    public int getRank() { return rank; }
    public void setRank(int r) { this.rank = r; }
    public boolean isEliminated() { return eliminated; }
    public void setEliminated(boolean e) { this.eliminated = e; }
    public int getEliminatedRound() { return eliminatedRound; }
    public void setEliminatedRound(int r) { this.eliminatedRound = r; }
    public boolean isBot() { return isBot; }
    public void setBot(boolean b) { this.isBot = b; }
    public boolean isGuest() { return isGuest; }
    public void setGuest(boolean g) { this.isGuest = g; }
}
