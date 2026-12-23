package com.cricauction.modules.analytics.service;

import com.cricauction.modules.analytics.entity.MatchMvpPoints;
import com.cricauction.modules.analytics.repository.MatchMvpPointsRepository;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.scoring.entity.MatchDelivery;
import com.cricauction.modules.scoring.entity.MatchPlayerStats;
import com.cricauction.modules.scoring.repository.MatchDeliveryRepository;
import com.cricauction.modules.scoring.repository.MatchPlayerStatsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsPersistenceService {

    private final MatchMvpPointsRepository mvpPointsRepository;
    private final MatchPlayerStatsRepository playerStatsRepository;
    private final MatchDeliveryRepository deliveryRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireAnalyticsAdvisoryLock(Long matchId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 4000000000L + matchId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void computeAndPersistMvpPoints(Match match) {
        acquireAnalyticsAdvisoryLock(match.getId());

        List<MatchPlayerStats> allStats = playerStatsRepository.findByMatchIdAndInningsNumber(match.getId(), 1);
        allStats.addAll(playerStatsRepository.findByMatchIdAndInningsNumber(match.getId(), 2));

        // Group stats per player across both innings
        Map<String, MatchMvpPoints> playerMvpMap = new HashMap<>();

        for (MatchPlayerStats ps : allStats) {
            String pId = ps.getPlayerId();
            MatchMvpPoints entry = playerMvpMap.computeIfAbsent(pId, k -> MatchMvpPoints.builder()
                    .match(match)
                    .playerId(pId)
                    .playerName(ps.getPlayerName() != null ? ps.getPlayerName() : "Player " + pId)
                    .battingPoints(0.0)
                    .bowlingPoints(0.0)
                    .fieldingPoints(0.0)
                    .totalPoints(0.0)
                    .build());

            // Batting points: 1 pt per run, 1 bonus per four, 2 bonus per six, milestone bonuses
            double batPts = (ps.getBattingRuns() * 1.0) + (ps.getFours() * 1.0) + (ps.getSixes() * 2.0);
            if (ps.getBattingRuns() >= 50) batPts += 8.0;
            if (ps.getBattingRuns() >= 100) batPts += 16.0;

            // Bowling points: 25 pts per wicket, 12 per maiden, 1 per dot ball
            double bowlPts = (ps.getWicketsTaken() * 25.0) + (ps.getMaidenOvers() * 12.0) + (ps.getDotsBowled() * 1.0);

            entry.setBattingPoints(entry.getBattingPoints() + batPts);
            entry.setBowlingPoints(entry.getBowlingPoints() + bowlPts);
        }

        // Calculate Fielding points from deliveries (catches, runouts)
        List<MatchDelivery> deliveries = deliveryRepository.findActiveDeliveriesByInningsAsc(match.getId(), 1);
        deliveries.addAll(deliveryRepository.findActiveDeliveriesByInningsAsc(match.getId(), 2));

        for (MatchDelivery d : deliveries) {
            if (d.getIsWicket() && d.getPrimaryFielderId() != null) {
                String fId = d.getPrimaryFielderId();
                MatchMvpPoints entry = playerMvpMap.computeIfAbsent(fId, k -> MatchMvpPoints.builder()
                        .match(match)
                        .playerId(fId)
                        .playerName("Player " + fId)
                        .battingPoints(0.0)
                        .bowlingPoints(0.0)
                        .fieldingPoints(0.0)
                        .totalPoints(0.0)
                        .build());
                entry.setFieldingPoints(entry.getFieldingPoints() + 10.0);
            }
        }

        // Sort by total points descending to assign ranks
        List<MatchMvpPoints> sortedEntries = new ArrayList<>(playerMvpMap.values());
        for (MatchMvpPoints p : sortedEntries) {
            double tot = Math.round((p.getBattingPoints() + p.getBowlingPoints() + p.getFieldingPoints()) * 10.0) / 10.0;
            p.setTotalPoints(tot);
        }
        sortedEntries.sort((a, b) -> Double.compare(b.getTotalPoints(), a.getTotalPoints()));

        int rank = 1;
        for (MatchMvpPoints p : sortedEntries) {
            p.setRank(rank++);
            Optional<MatchMvpPoints> existing = mvpPointsRepository.findByMatchIdAndPlayerId(match.getId(), p.getPlayerId());
            if (existing.isPresent()) {
                MatchMvpPoints ex = existing.get();
                ex.setBattingPoints(p.getBattingPoints());
                ex.setBowlingPoints(p.getBowlingPoints());
                ex.setFieldingPoints(p.getFieldingPoints());
                ex.setTotalPoints(p.getTotalPoints());
                ex.setRank(p.getRank());
                mvpPointsRepository.save(ex);
            } else {
                mvpPointsRepository.save(p);
            }
        }
    }
}
