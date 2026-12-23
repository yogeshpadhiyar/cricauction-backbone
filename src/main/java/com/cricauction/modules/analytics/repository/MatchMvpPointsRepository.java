package com.cricauction.modules.analytics.repository;

import com.cricauction.modules.analytics.entity.MatchMvpPoints;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchMvpPointsRepository extends JpaRepository<MatchMvpPoints, Long> {
    List<MatchMvpPoints> findByMatchIdOrderByRankAsc(Long matchId);
    Optional<MatchMvpPoints> findByMatchIdAndPlayerId(Long matchId, String playerId);
    long countByMatchId(Long matchId);
}
