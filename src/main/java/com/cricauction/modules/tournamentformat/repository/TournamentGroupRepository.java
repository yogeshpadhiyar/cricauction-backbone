package com.cricauction.modules.tournamentformat.repository;

import com.cricauction.modules.tournamentformat.entity.TournamentGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TournamentGroupRepository extends JpaRepository<TournamentGroup, Long> {
    List<TournamentGroup> findByTournamentId(Long tournamentId);
    Optional<TournamentGroup> findByTournamentIdAndGroupName(Long tournamentId, String groupName);
}
