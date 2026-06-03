package com.quizbattle.repository;

import com.quizbattle.entity.PlayerScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface PlayerScoreRepository extends JpaRepository<PlayerScore, Long> {

    @Query("""
        SELECT ps.username, SUM(ps.score) as totalScore, 
               SUM(CASE WHEN ps.rank = 1 THEN 1 ELSE 0 END) as wins,
               COUNT(ps) as games
        FROM PlayerScore ps
        WHERE ps.isBot = false AND ps.isGuest = false
        GROUP BY ps.username
        ORDER BY totalScore DESC
        LIMIT 20
    """)
    List<Object[]> findLeaderboardData();
}
