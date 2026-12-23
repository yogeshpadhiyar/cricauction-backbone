package com.cricauction.modules.rainanddls.repository;

import com.cricauction.modules.rainanddls.entity.MatchDlsState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MatchDlsStateRepository extends JpaRepository<MatchDlsState, Long> {
    Optional<MatchDlsState> findByMatchId(Long matchId);
}
