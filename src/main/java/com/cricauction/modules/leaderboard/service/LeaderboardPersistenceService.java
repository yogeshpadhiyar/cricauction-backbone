package com.cricauction.modules.leaderboard.service;

import com.cricauction.modules.leaderboard.repository.LeaderboardSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeaderboardPersistenceService {

    private final LeaderboardSnapshotRepository snapshotRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireLeaderboardAdvisoryLock() {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 15000000000L), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void recordLeaderboardSnapshot(String type, String scope, String scopeValue, String period, String format, String dataJson, int totalCount) {
        acquireLeaderboardAdvisoryLock();

        jdbcTemplate.update(
                "INSERT INTO leaderboard_snapshots (snapshot_type, scope, scope_value, period, format, data_json, total_count, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (snapshot_type, scope, scope_value, period, format) DO UPDATE SET " +
                "data_json = EXCLUDED.data_json, total_count = EXCLUDED.total_count, updated_at = CURRENT_TIMESTAMP",
                type, scope, scopeValue, period, format, dataJson, totalCount
        );
    }
}
