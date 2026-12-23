package com.cricauction.modules.tournamentformat.repository;

import com.cricauction.modules.tournamentformat.entity.TournamentPlayoff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TournamentPlayoffRepository extends JpaRepository<TournamentPlayoff, Long> {

    @Query("SELECT p FROM TournamentPlayoff p LEFT JOIN FETCH p.team1 LEFT JOIN FETCH p.team2 LEFT JOIN FETCH p.match WHERE p.tournament.id = :tournId")
    List<TournamentPlayoff> findByTournamentIdWithTeams(@Param("tournId") Long tournId);

    Optional<TournamentPlayoff> findByTournamentIdAndSlotName(Long tournamentId, String slotName);

    Optional<TournamentPlayoff> findByTournamentIdAndMatchId(Long tournamentId, Long matchId);
}
