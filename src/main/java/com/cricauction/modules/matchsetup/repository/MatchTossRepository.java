package com.cricauction.modules.matchsetup.repository;

import com.cricauction.modules.matchsetup.entity.MatchToss;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MatchTossRepository extends JpaRepository<MatchToss, Long> {
    @Query("SELECT t FROM MatchToss t LEFT JOIN FETCH t.callingTeam LEFT JOIN FETCH t.winnerTeam WHERE t.match.id = :matchId")
    Optional<MatchToss> findByMatchIdWithTeams(@Param("matchId") Long matchId);

    Optional<MatchToss> findByMatchId(Long matchId);
}
