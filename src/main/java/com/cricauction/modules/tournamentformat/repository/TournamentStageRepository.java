package com.cricauction.modules.tournamentformat.repository;

import com.cricauction.modules.tournamentformat.entity.TournamentStage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TournamentStageRepository extends JpaRepository<TournamentStage, Long> {
    Optional<TournamentStage> findByTournamentId(Long tournamentId);
}
