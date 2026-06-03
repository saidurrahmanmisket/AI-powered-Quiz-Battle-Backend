package com.quizbattle.service;

import com.quizbattle.dto.LeaderboardEntryDto;
import com.quizbattle.repository.PlayerScoreRepository;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
public class LeaderboardService {

    private final PlayerScoreRepository playerScoreRepo;

    public LeaderboardService(PlayerScoreRepository playerScoreRepo) {
        this.playerScoreRepo = playerScoreRepo;
    }

    public List<LeaderboardEntryDto> getTopPlayers() {
        List<Object[]> rows = playerScoreRepo.findLeaderboardData();
        List<LeaderboardEntryDto> result = new ArrayList<>();
        int rank = 1;
        for (Object[] row : rows) {
            String username   = (String)  row[0];
            long   totalScore = ((Number)  row[1]).longValue();
            int    wins       = ((Number)  row[2]).intValue();
            int    games      = ((Number)  row[3]).intValue();
            result.add(new LeaderboardEntryDto(rank++, username, totalScore, wins, games));
        }
        return result;
    }
}
