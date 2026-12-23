package com.cricauction.modules.tournamentformat.repository;

import com.cricauction.modules.tournamentformat.entity.TournamentTieBreakerRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TournamentTieBreakerRuleRepository extends JpaRepository<TournamentTieBreakerRule, Long> {
    Optional<TournamentTieBreakerRule> findByTournamentId(Long tournamentId);
}
