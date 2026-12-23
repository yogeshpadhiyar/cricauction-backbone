package com.cricauction.modules.milestones.repository;

import com.cricauction.modules.milestones.entity.TournamentAward;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TournamentAwardRepository extends JpaRepository<TournamentAward, Long> {
    Optional<TournamentAward> findByTournamentId(Long tournamentId);
}
