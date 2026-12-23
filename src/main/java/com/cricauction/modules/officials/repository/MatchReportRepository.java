package com.cricauction.modules.officials.repository;

import com.cricauction.modules.officials.entity.MatchReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MatchReportRepository extends JpaRepository<MatchReport, Long> {
    Optional<MatchReport> findByMatchId(Long matchId);
}
