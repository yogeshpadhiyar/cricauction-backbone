package com.cricauction.modules.rainanddls.repository;

import com.cricauction.modules.rainanddls.entity.MatchInterruption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MatchInterruptionRepository extends JpaRepository<MatchInterruption, Long> {
    List<MatchInterruption> findByMatchIdOrderByInterruptedAtDesc(Long matchId);
}
