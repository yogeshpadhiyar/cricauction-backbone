package com.cricauction.modules.matchsetup.repository;

import com.cricauction.modules.matchsetup.entity.MatchLineup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchLineupRepository extends JpaRepository<MatchLineup, Long> {
    Optional<MatchLineup> findByMatchIdAndTeamId(Long matchId, Long teamId);

    @Query("SELECT l FROM MatchLineup l JOIN FETCH l.team WHERE l.match.id = :matchId")
    List<MatchLineup> findByMatchIdWithTeam(@Param("matchId") Long matchId);
}
