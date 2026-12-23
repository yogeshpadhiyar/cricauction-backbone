package com.cricauction.modules.careerstats.service;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.careerstats.entity.*;
import com.cricauction.modules.careerstats.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class CareerStatsPersistenceService {

    private final PlayerBattingStatRepository battingRepository;
    private final PlayerBowlingStatRepository bowlingRepository;
    private final PlayerFieldingStatRepository fieldingRepository;
    private final PlayerMvpPointRepository mvpPointRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireCareerStatsAdvisoryLock(Long userId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 13000000000L + userId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void recordBattingPerformance(User user, String format, int runs, int balls, int fours, int sixes, boolean isNotOut) {
        acquireCareerStatsAdvisoryLock(user.getId());

        String fmt = (format != null && !format.isBlank()) ? format.toUpperCase() : "T20";

        jdbcTemplate.update(
                "INSERT INTO player_batting_stats (user_id, format, period, matches, innings, not_outs, runs, highest_score, average, strike_rate, hundreds, fifties, thirties, fours, sixes, ducks, dismissal_json, form_last5_json, mvp_points, created_at, updated_at) " +
                "VALUES (?, ?, 'ALL', 1, 1, ?, ?, ?, 0, 0, 0, 0, 0, ?, ?, 0, '{\"caught\":1}', '[]', ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (user_id, format, period) DO UPDATE SET " +
                "matches = player_batting_stats.matches + 1, " +
                "innings = player_batting_stats.innings + 1, " +
                "runs = player_batting_stats.runs + EXCLUDED.runs, " +
                "highest_score = GREATEST(player_batting_stats.highest_score, EXCLUDED.highest_score), " +
                "fours = player_batting_stats.fours + EXCLUDED.fours, " +
                "sixes = player_batting_stats.sixes + EXCLUDED.sixes, " +
                "not_outs = player_batting_stats.not_outs + EXCLUDED.not_outs, " +
                "mvp_points = player_batting_stats.mvp_points + EXCLUDED.mvp_points, " +
                "updated_at = CURRENT_TIMESTAMP",
                user.getId(), fmt, isNotOut ? 1 : 0, runs, runs, fours, sixes, runs / 2
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void recordBowlingPerformance(User user, String format, BigDecimal overs, int maidens, int runs, int wickets) {
        acquireCareerStatsAdvisoryLock(user.getId());

        String fmt = (format != null && !format.isBlank()) ? format.toUpperCase() : "T20";

        jdbcTemplate.update(
                "INSERT INTO player_bowling_stats (user_id, format, period, matches, innings, overs, maidens, runs, wickets, best_innings, average, economy, strike_rate, four_wicket_hauls, five_wicket_hauls, wides_bowled, noballs, created_at, updated_at) " +
                "VALUES (?, ?, 'ALL', 1, 1, ?, ?, ?, ?, '0/0', 0, 0, 0, 0, 0, 0, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (user_id, format, period) DO UPDATE SET " +
                "matches = player_bowling_stats.matches + 1, " +
                "innings = player_bowling_stats.innings + 1, " +
                "overs = player_bowling_stats.overs + EXCLUDED.overs, " +
                "maidens = player_bowling_stats.maidens + EXCLUDED.maidens, " +
                "runs = player_bowling_stats.runs + EXCLUDED.runs, " +
                "wickets = player_bowling_stats.wickets + EXCLUDED.wickets, " +
                "updated_at = CURRENT_TIMESTAMP",
                user.getId(), fmt, overs, maidens, runs, wickets
        );
    }
}
