package com.cricauction.modules.matchsetup.repository;

import com.cricauction.modules.matchsetup.entity.MatchSubstitution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MatchSubstitutionRepository extends JpaRepository<MatchSubstitution, Long> {
    List<MatchSubstitution> findByMatchIdOrderByCreatedAtAsc(Long matchId);
    List<MatchSubstitution> findByMatchIdAndTeamIdOrderByCreatedAtAsc(Long matchId, Long teamId);
}
