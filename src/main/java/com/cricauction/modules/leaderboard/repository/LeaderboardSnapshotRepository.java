package com.cricauction.modules.leaderboard.repository;

import com.cricauction.modules.leaderboard.entity.LeaderboardSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LeaderboardSnapshotRepository extends JpaRepository<LeaderboardSnapshot, Long> {
    Optional<LeaderboardSnapshot> findBySnapshotTypeAndScopeAndScopeValueAndPeriodAndFormat(
            String snapshotType, String scope, String scopeValue, String period, String format
    );
}
