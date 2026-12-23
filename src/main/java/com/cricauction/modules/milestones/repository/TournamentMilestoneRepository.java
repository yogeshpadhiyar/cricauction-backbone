package com.cricauction.modules.milestones.repository;

import com.cricauction.modules.milestones.entity.TournamentMilestone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TournamentMilestoneRepository extends JpaRepository<TournamentMilestone, Long> {
    Optional<TournamentMilestone> findByTournamentId(Long tournamentId);
}
