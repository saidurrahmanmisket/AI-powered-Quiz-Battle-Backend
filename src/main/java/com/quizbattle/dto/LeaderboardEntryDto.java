package com.quizbattle.dto;

public class LeaderboardEntryDto {
    private int rank;
    private String username;
    private long totalScore;
    private int wins;
    private int gamesPlayed;

    public LeaderboardEntryDto() {}

    public LeaderboardEntryDto(int rank, String username, long totalScore,
                                int wins, int gamesPlayed) {
        this.rank        = rank;
        this.username    = username;
        this.totalScore  = totalScore;
        this.wins        = wins;
        this.gamesPlayed = gamesPlayed;
    }

    public int getRank()           { return rank; }
    public String getUsername()    { return username; }
    public long getTotalScore()    { return totalScore; }
    public int getWins()           { return wins; }
    public int getGamesPlayed()    { return gamesPlayed; }
}
