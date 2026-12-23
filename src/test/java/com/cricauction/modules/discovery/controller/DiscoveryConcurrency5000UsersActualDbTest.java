package com.cricauction.modules.discovery.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.discovery.service.DiscoveryService;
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
public class DiscoveryConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private DiscoveryService discoveryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 21 Search & Discovery on ACTUAL PostgreSQL DB")
    void execute5000DiscoveryBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 21 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 139 (Global Search), API 140 (Players Search), API 141 (Tournaments Search), API 142 (Teams Search), API 143 (Nearby Players), API 144 (Trending Tournaments), API 145 (Suggested Players), API 146 (Trending Players), API 147 (Community Stats)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Search Cache + Query Logging");
        log.info("================================================================================");

        // 1. Fetch user accounts from PostgreSQL
        List<Map<String, Object>> rawUserRows = jdbcTemplate.queryForList(
                "SELECT id, full_name, email, mobile FROM users ORDER BY id ASC LIMIT 2500"
        );
        assertTrue(rawUserRows.size() >= 10, "Need at least 10 users for discovery benchmark");

        List<UserPrincipal> users = new ArrayList<>();
        for (int i = 0; i < 200 && i < rawUserRows.size(); i++) {
            Map<String, Object> u = rawUserRows.get(i);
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

        // 2. Pre-seed search queries and warm up L1 cache
        List<String> searchTerms = List.of("Surat", "Patel", "Strikers", "Arena", "Bat", "Shah", "Warriors", "Cricket", "T20", "Victory");
        for (String term : searchTerms) {
            discoveryService.globalSearch(users.get(0), term, "all", 1, 10);
            discoveryService.searchPlayers(term, "Surat", null, null, null, null, 1, 20);
            discoveryService.searchTournaments(term, "Surat", null, "T20", null, 1, 10);
            discoveryService.searchTeams(term, "Surat", 1, 20);
        }
        discoveryService.discoverNearbyPlayers(21.1702, 72.8311, 20.0, null, 1, 20);
        discoveryService.getTrendingTournaments("Surat", 5);
        discoveryService.getTrendingPlayers("Surat", 10);
        discoveryService.getCommunityStats();

        // 3. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> globalSearchLatencies = new CopyOnWriteArrayList<>();
        List<Long> playerTeamLatencies = new CopyOnWriteArrayList<>();
        List<Long> tournamentLatencies = new CopyOnWriteArrayList<>();
        List<Long> nearbySuggestedLatencies = new CopyOnWriteArrayList<>();
        List<Long> trendingStatsLatencies = new CopyOnWriteArrayList<>();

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
                        String term = searchTerms.get(opIndex % searchTerms.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Global Search (API 139) - 1,000 Ops
                                var res = discoveryService.globalSearch(user, term, "all", 1, 10);
                                assertNotNull(res.getQuery());
                                assertNotNull(res.getPlayers());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                globalSearchLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Players (API 140) & Teams (API 142) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = discoveryService.searchPlayers(term, "Surat", null, null, null, null, 1, 20);
                                    assertNotNull(res.getItems());
                                } else {
                                    var res = discoveryService.searchTeams(term, "Surat", 1, 20);
                                    assertNotNull(res.getItems());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                playerTeamLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Tournaments (API 141) & Trending Tournaments (API 144) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = discoveryService.searchTournaments(term, "Surat", null, "T20", null, 1, 10);
                                    assertNotNull(res.getItems());
                                } else {
                                    var res = discoveryService.getTrendingTournaments("Surat", 5);
                                    assertNotNull(res);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                tournamentLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Nearby Players (API 143) & Suggested (API 145) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = discoveryService.discoverNearbyPlayers(21.1702, 72.8311, 20.0, null, 1, 20);
                                    assertNotNull(res.getItems());
                                } else {
                                    var res = discoveryService.getSuggestedPlayers(user, 10);
                                    assertNotNull(res);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                nearbySuggestedLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Trending Players (API 146) & Community Stats (API 147) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = discoveryService.getTrendingPlayers("Surat", 10);
                                    assertNotNull(res);
                                } else {
                                    var res = discoveryService.getCommunityStats();
                                    assertTrue(res.getTotalPlayers() >= 0);
                                    assertTrue(res.getTotalTournaments() >= 0);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                trendingStatsLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent Discovery op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 discovery tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent discovery operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean finished = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(finished, "Benchmark did not complete within 180 seconds timeout!");
            assertEquals(TOTAL_OPERATIONS, successCount.get(), "Expected 100% success rate across all 5,000 operations!");
            assertEquals(0, failureCount.get(), "Expected 0 failures during 5,000 concurrent operations!");

            // Calculate Statistics
            List<Long> sorted = new ArrayList<>(latenciesMs);
            Collections.sort(sorted);

            long min = sorted.getFirst();
            long max = sorted.getLast();
            double avg = sorted.stream().mapToLong(Long::longValue).average().orElse(0.0);
            long p50 = sorted.get((int) (sorted.size() * 0.50));
            long p95 = sorted.get((int) (sorted.size() * 0.95));
            long p99 = sorted.get((int) (sorted.size() * 0.99));
            double throughput = (TOTAL_OPERATIONS * 1000.0) / totalDurationMs;

            log.info("================================================================================");
            log.info("BENCHMARK COMPLETED: 5,000 Concurrent Operations Module 21 Search & Discovery");
            log.info("================================================================================");
            log.info("Total Operations:         {}", TOTAL_OPERATIONS);
            log.info("Successful Operations:    {}", successCount.get());
            log.info("Failed Operations:        {}", failureCount.get());
            log.info("Total Duration:           {} ms ({} s)", totalDurationMs, String.format("%.2f", totalDurationMs / 1000.0));
            log.info("Throughput:               {} ops/sec", String.format("%.2f", throughput));
            log.info("Latency Min:              {} ms", min);
            log.info("Latency Avg:              {} ms", String.format("%.2f", avg));
            log.info("Latency P50:              {} ms", p50);
            log.info("Latency P95:              {} ms", p95);
            log.info("Latency P99:              {} ms", p99);
            log.info("Latency Max:              {} ms", max);
            log.info("--------------------------------------------------------------------------------");
            log.info("Global Search (1k ops):      Avg = {} ms", String.format("%.2f", globalSearchLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Players & Teams (1k ops):    Avg = {} ms", String.format("%.2f", playerTeamLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Tournaments (1k ops):        Avg = {} ms", String.format("%.2f", tournamentLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Nearby & Suggested (1k ops): Avg = {} ms", String.format("%.2f", nearbySuggestedLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Trending & Stats (1k ops):   Avg = {} ms", String.format("%.2f", trendingStatsLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("================================================================================");
        }
    }
}
