package com.cricauction.modules.careerstats.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.careerstats.service.CareerStatsService;
import com.cricauction.security.UserPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
@ActiveProfiles("postgres")
public class CareerStatsConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private CareerStatsService careerStatsService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 11 Career Stats & CricInsights on ACTUAL PostgreSQL DB")
    void execute5000CareerStatsBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 11 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 73 (Batting), API 74 (Bowling), API 75 (Fielding), API 76 (MVP), API 77 (Match History), API 78 (Insights), API 79 (Tournaments), API 80 (Share Card)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Native Upsert + BoundedLruCache");
        log.info("================================================================================");

        // 1. Fetch or seed users in PostgreSQL
        List<Map<String, Object>> rawUserRows = jdbcTemplate.queryForList(
                "SELECT id, full_name, email, mobile FROM users ORDER BY id ASC LIMIT 2500"
        );

        if (rawUserRows.size() < 100) {
            log.info("Seeding user accounts into PostgreSQL database for 5,000 benchmark...");
            List<Object[]> userBatch = new ArrayList<>();
            for (int i = rawUserRows.size() + 1; i <= 200; i++) {
                userBatch.add(new Object[]{
                        "StatsUser " + i,
                        "statsuser" + i + "@cricauction-test.internal",
                        "+9181" + String.format("%08d", i),
                        "$2a$10$abcdefghijklmnopqrstuvwxyz1234567890",
                        true,
                        true
                });
            }
            jdbcTemplate.batchUpdate(
                    "INSERT INTO users (full_name, email, mobile, password_hash, is_email_verified, is_active) " +
                    "VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT (email) DO NOTHING",
                    userBatch
            );

            rawUserRows = jdbcTemplate.queryForList(
                    "SELECT id, full_name, email, mobile FROM users ORDER BY id ASC LIMIT 2500"
            );
        }

        final List<Map<String, Object>> userRows = Collections.unmodifiableList(rawUserRows);
        log.info("Loaded {} user accounts for benchmark.", userRows.size());

        // 2. Build test user principals
        List<UserPrincipal> users = new ArrayList<>();
        for (int i = 0; i < 200 && i < userRows.size(); i++) {
            Map<String, Object> u = userRows.get(i);
            users.add(UserPrincipal.builder()
                    .id(((Number) u.get("id")).longValue())
                    .fullName((String) u.get("full_name"))
                    .email((String) u.get("email"))
                    .mobile((String) u.get("mobile"))
                    .role(UserRole.PLAYER)
                    .roles(List.of("ROLE_PLAYER"))
                    .isVerified(true)
                    .isActive(true)
                    .authorities(List.of(new SimpleGrantedAuthority("ROLE_PLAYER")))
                    .build());
        }

        // 3. Pre-seed stats for initial 10 players
        for (int i = 0; i < 10; i++) {
            UserPrincipal u = users.get(i);
            careerStatsService.recordBattingPerformance(u.getId(), "T20", 45, 28, 4, 2, false);
            careerStatsService.recordBowlingPerformance(u.getId(), "T20", new BigDecimal("4.0"), 1, 24, 2);
        }

        // 4. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> battingLatencies = new CopyOnWriteArrayList<>();
        List<Long> bowlingLatencies = new CopyOnWriteArrayList<>();
        List<Long> fieldingMvpLatencies = new CopyOnWriteArrayList<>();
        List<Long> historyInsightsLatencies = new CopyOnWriteArrayList<>();
        List<Long> tourShareCardLatencies = new CopyOnWriteArrayList<>();

        long benchmarkStartTime;

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < TOTAL_OPERATIONS; i++) {
                final int opIndex = i;
                executor.submit(() -> {
                    readyLatch.countDown();
                    try {
                        startGun.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }

                    long startNano = System.nanoTime();
                    try {
                        int group = opIndex % 5;
                        UserPrincipal user = users.get(opIndex % users.size());
                        String userIdStr = "usr_" + user.getId();

                        switch (group) {
                            case 0 -> {
                                // Group 0: Batting Stats (API 73) & Mutation - 1,000 Ops
                                if (opIndex % 10 == 0) {
                                    careerStatsService.recordBattingPerformance(user.getId(), "T20", 25, 18, 2, 1, true);
                                }
                                var res = careerStatsService.getBattingStats(user, userIdStr, "all", "T20");
                                assertNotNull(res.getBattingStats());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                battingLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Bowling Stats (API 74) - 1,000 Ops
                                var res = careerStatsService.getBowlingStats(user, userIdStr, "all", "T20");
                                assertNotNull(res.getBowlingStats());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                bowlingLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Fielding Stats (API 75) & MVP Points (API 76) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = careerStatsService.getFieldingStats(user, userIdStr);
                                    assertNotNull(res.getFieldingStats());
                                } else {
                                    var res = careerStatsService.getMvpStats(user, userIdStr, "city", "Surat");
                                    assertNotNull(res.getMvpPoints());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                fieldingMvpLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Match History (API 77) & CricInsights (API 78) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = careerStatsService.getMatchHistory(user, userIdStr, 1, 10, "T20");
                                    assertNotNull(res.getItems());
                                } else {
                                    var res = careerStatsService.getPlayerInsights(user, userIdStr, "last10matches");
                                    assertNotNull(res.getFormSummary());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                historyInsightsLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Tournaments (API 79) & Share Card (API 80) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = careerStatsService.getPlayerTournaments(user, userIdStr, 1, 10);
                                    assertNotNull(res.getItems());
                                } else {
                                    var res = careerStatsService.getShareCard(user, userIdStr, "match_01");
                                    assertNotNull(res.getShareCardUrl());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                tourShareCardLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent stats op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 career stats tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent career stats operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Career stats benchmark finished in {} ms", totalDurationMs);

            // 5. Performance Statistics & Assertions
            Collections.sort(latenciesMs);
            long minLatency = latenciesMs.isEmpty() ? 0 : latenciesMs.get(0);
            long maxLatency = latenciesMs.isEmpty() ? 0 : latenciesMs.get(latenciesMs.size() - 1);
            double avgLatency = latenciesMs.stream().mapToLong(Long::longValue).average().orElse(0.0);
            long p50 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.50));
            long p95 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.95));
            long p99 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.99));
            double throughput = (TOTAL_OPERATIONS * 1000.0) / totalDurationMs;

            log.info("================================================================================");
            log.info("MODULE 11 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
            log.info("================================================================================");
            log.info("Total Operations  : {}", TOTAL_OPERATIONS);
            log.info("Successful Ops    : {}", successCount.get());
            log.info("Failed Ops        : {}", failureCount.get());
            log.info("Success Rate      : {}%", String.format("%.2f", (successCount.get() * 100.0) / TOTAL_OPERATIONS));
            log.info("Total Duration    : {} ms ({} sec)", totalDurationMs, String.format("%.2f", totalDurationMs / 1000.0));
            log.info("Throughput        : {} ops/sec", String.format("%.1f", throughput));
            log.info("Latency Min       : {} ms", minLatency);
            log.info("Latency Avg       : {} ms", String.format("%.2f", avgLatency));
            log.info("Latency P50       : {} ms", p50);
            log.info("Latency P95       : {} ms", p95);
            log.info("Latency P99       : {} ms", p99);
            log.info("Latency Max       : {} ms", maxLatency);
            log.info("--------------------------------------------------------------------------------");
            log.info("Group 0 (API 73 Batting Stats)     Avg Latency: {} ms ({} ops)", avg(battingLatencies), battingLatencies.size());
            log.info("Group 1 (API 74 Bowling Stats)     Avg Latency: {} ms ({} ops)", avg(bowlingLatencies), bowlingLatencies.size());
            log.info("Group 2 (API 75/76 Fielding/MVP)   Avg Latency: {} ms ({} ops)", avg(fieldingMvpLatencies), fieldingMvpLatencies.size());
            log.info("Group 3 (API 77/78 History/Insights) Avg Latency: {} ms ({} ops)", avg(historyInsightsLatencies), historyInsightsLatencies.size());
            log.info("Group 4 (API 79/80 Tourn/ShareCard) Avg Latency: {} ms ({} ops)", avg(tourShareCardLatencies), tourShareCardLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 6. Database Verification: Check persisted records in PostgreSQL
            Integer persistedBattingStats = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM player_batting_stats", Integer.class
            );
            Integer persistedBowlingStats = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM player_bowling_stats", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Batting Stats = {}", persistedBattingStats);
            log.info("POSTGRESQL AUDIT: Persisted Bowling Stats = {}", persistedBowlingStats);

            assertTrue(persistedBattingStats != null && persistedBattingStats >= 10, "Batting stats must be persisted");
            assertTrue(persistedBowlingStats != null && persistedBowlingStats >= 10, "Bowling stats must be persisted");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
