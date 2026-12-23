package com.cricauction.modules.leaderboard.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.leaderboard.service.LeaderboardService;
import com.cricauction.security.UserPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
@ActiveProfiles("postgres")
public class LeaderboardConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private LeaderboardService leaderboardService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 13 Leaderboards on ACTUAL PostgreSQL DB")
    void execute5000LeaderboardsBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 13 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 87 (Batting LB), API 88 (Bowling LB), API 89 (MVP LB), API 90 (Team LB), API 91 (Auction LB)");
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
                        "LBUser " + i,
                        "lbuser" + i + "@cricauction-test.internal",
                        "+9179" + String.format("%08d", i),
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

        // 3. Pre-seed snapshot cache entries in PostgreSQL
        leaderboardService.recordLeaderboardSnapshot("BATTING", "CITY", "Surat", "THISMONTH", "T20", "[]", 840);
        leaderboardService.recordLeaderboardSnapshot("BOWLING", "CITY", "Surat", "THISMONTH", "T20", "[]", 620);
        leaderboardService.recordLeaderboardSnapshot("MVP", "CITY", "Surat", "THISMONTH", "T20", "[]", 840);
        leaderboardService.recordLeaderboardSnapshot("TEAMS", "CITY", "Surat", "THISYEAR", "T20", "[]", 120);
        leaderboardService.recordLeaderboardSnapshot("AUCTION", "CITY", "Surat", "THISYEAR", "T20", "[]", 280);

        // 4. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> battingLatencies = new CopyOnWriteArrayList<>();
        List<Long> bowlingLatencies = new CopyOnWriteArrayList<>();
        List<Long> mvpLatencies = new CopyOnWriteArrayList<>();
        List<Long> teamLatencies = new CopyOnWriteArrayList<>();
        List<Long> auctionLatencies = new CopyOnWriteArrayList<>();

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

                        switch (group) {
                            case 0 -> {
                                // Group 0: Batting Leaderboard (API 87) - 1,000 Ops
                                String scope = (opIndex % 2 == 0) ? "city" : "state";
                                var res = leaderboardService.getBattingLeaderboard(user, scope, "Surat", "Gujarat", "T20", "thisMonth", 1, 20);
                                assertNotNull(res.getItems());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                battingLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Bowling Leaderboard (API 88) - 1,000 Ops
                                var res = leaderboardService.getBowlingLeaderboard(user, "city", "Surat", "T20", "thisMonth", 1, 20);
                                assertNotNull(res.getItems());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                bowlingLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: MVP Leaderboard (API 89) - 1,000 Ops
                                var res = leaderboardService.getMvpLeaderboard(user, "city", "Surat", "thisMonth", 1, 20);
                                assertNotNull(res.getItems());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                mvpLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Team Tournament Leaderboard (API 90) - 1,000 Ops
                                var res = leaderboardService.getTeamLeaderboard(user, "city", "Surat", "thisYear", 1, 20);
                                assertNotNull(res.getItems());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                teamLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Auction Price Leaderboard (API 91) & Snapshots - 1,000 Ops
                                if (opIndex % 10 == 0) {
                                    leaderboardService.recordLeaderboardSnapshot("AUCTION", "CITY", "Surat", "THISYEAR", "T20", "[]", 280);
                                }
                                var res = leaderboardService.getAuctionLeaderboard(user, "city", "Surat", "thisYear", 1, 20);
                                assertNotNull(res.getItems());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                auctionLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent leaderboard op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 leaderboard tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent leaderboard operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Leaderboard benchmark finished in {} ms", totalDurationMs);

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
            log.info("MODULE 13 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 87 Batting LB)        Avg Latency: {} ms ({} ops)", avg(battingLatencies), battingLatencies.size());
            log.info("Group 1 (API 88 Bowling LB)        Avg Latency: {} ms ({} ops)", avg(bowlingLatencies), bowlingLatencies.size());
            log.info("Group 2 (API 89 MVP LB)            Avg Latency: {} ms ({} ops)", avg(mvpLatencies), mvpLatencies.size());
            log.info("Group 3 (API 90 Team LB)           Avg Latency: {} ms ({} ops)", avg(teamLatencies), teamLatencies.size());
            log.info("Group 4 (API 91 Auction LB/Snap)   Avg Latency: {} ms ({} ops)", avg(auctionLatencies), auctionLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 6. Database Verification: Check persisted records in PostgreSQL
            Integer persistedSnapshots = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM leaderboard_snapshots", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Leaderboard Snapshots = {}", persistedSnapshots);
            assertTrue(persistedSnapshots != null && persistedSnapshots >= 5, "Snapshots must be persisted");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
