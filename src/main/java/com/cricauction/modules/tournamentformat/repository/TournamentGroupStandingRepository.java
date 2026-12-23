package com.cricauction.modules.tournamentformat.repository;

import com.cricauction.modules.tournamentformat.entity.TournamentGroupStanding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TournamentGroupStandingRepository extends JpaRepository<TournamentGroupStanding, Long> {

    @Query("SELECT s FROM TournamentGroupStanding s JOIN FETCH s.team WHERE s.tournament.id = :tournId AND LOWER(s.groupName) = LOWER(:groupName) ORDER BY s.rank ASC, s.points DESC, s.nrr DESC")
    List<TournamentGroupStanding> findByTournamentIdAndGroupNameOrderByRankAsc(@Param("tournId") Long tournId, @Param("groupName") String groupName);

    List<TournamentGroupStanding> findByTournamentId(Long tournamentId);

    Optional<TournamentGroupStanding> findByTournamentIdAndGroupNameAndTeamId(Long tournamentId, String groupName, Long teamId);
}
