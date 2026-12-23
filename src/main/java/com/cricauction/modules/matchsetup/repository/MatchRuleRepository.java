package com.cricauction.modules.matchsetup.repository;

import com.cricauction.modules.matchsetup.entity.MatchRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MatchRuleRepository extends JpaRepository<MatchRule, Long> {
    Optional<MatchRule> findByMatchId(Long matchId);
}
