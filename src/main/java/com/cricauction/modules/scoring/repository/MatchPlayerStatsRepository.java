package com.cricauction.modules.scoring.repository;

import com.cricauction.modules.scoring.entity.MatchPlayerStats;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchPlayerStatsRepository extends JpaRepository<MatchPlayerStats, Long> {

    Optional<MatchPlayerStats> findByMatchIdAndInningsNumberAndPlayerId(Long matchId, Integer inningsNumber, String playerId);

    @Query("SELECT s FROM MatchPlayerStats s WHERE s.match.id = :matchId AND s.inningsNumber = :innings ORDER BY s.battingRuns DESC, s.ballsFaced ASC")
    List<MatchPlayerStats> findBattingStatsByInnings(@Param("matchId") Long matchId, @Param("innings") Integer innings);

    @Query("SELECT s FROM MatchPlayerStats s WHERE s.match.id = :matchId AND s.inningsNumber = :innings AND (s.oversBowled > 0 OR s.ballsBowledInCurrentOver > 0) ORDER BY s.wicketsTaken DESC, s.runsConceded ASC")
    List<MatchPlayerStats> findBowlingStatsByInnings(@Param("matchId") Long matchId, @Param("innings") Integer innings);

    List<MatchPlayerStats> findByMatchIdAndInningsNumber(Long matchId, Integer inningsNumber);
}
