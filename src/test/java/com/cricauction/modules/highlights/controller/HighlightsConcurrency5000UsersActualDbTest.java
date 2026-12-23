package com.cricauction.modules.highlights.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.highlights.dto.request.GenerateHighlightRequest;
import com.cricauction.modules.highlights.dto.request.ShareHighlightRequest;
import com.cricauction.modules.highlights.service.HighlightsService;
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
public class HighlightsConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private HighlightsService highlightsService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 19 AI Highlights & Sharing on ACTUAL PostgreSQL DB")
    void execute5000HighlightsBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 19 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 134 (Generate Highlights), API 135 (Get Highlights), API 136 (Share URL), API 137 (Share Card), API 138 (Tournament Reel)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Atomic Highlight Ingestion + BoundedLruCache");
        log.info("================================================================================");

        // 1. Fetch user accounts from PostgreSQL
        List<Map<String, Object>> rawUserRows = jdbcTemplate.queryForList(
                "SELECT id, full_name, email, mobile FROM users ORDER BY id ASC LIMIT 2500"
        );
        assertTrue(rawUserRows.size() >= 10, "Need at least 10 users for highlights benchmark");

        List<UserPrincipal> users = new ArrayList<>();
        for (int i = 0; i < 200 && i < rawUserRows.size(); i++) {
            Map<String, Object> u = rawUserRows.get(i);
            users.add(UserPrincipal.builder()
                    .id(((Number) u.get("id")).longValue())
                    .fullName((String) u.get("full_name"))
                    .email((String) u.get("email"))
                    .mobile((String) u.get("mobile"))
                    .role(UserRole.ORGANIZER)
                    .roles(List.of("ROLE_ORGANIZER"))
                    .isVerified(true)
                    .isActive(true)
                    .authorities(List.of(new SimpleGrantedAuthority("ROLE_ORGANIZER")))
                    .build());
        }

        // 2. Fetch tournament and matches
        String tournamentPublicId = jdbcTemplate.queryForObject("SELECT public_id FROM tournaments ORDER BY id ASC LIMIT 1", String.class);
        Long tournamentId = jdbcTemplate.queryForObject("SELECT id FROM tournaments ORDER BY id ASC LIMIT 1", Long.class);

        List<String> matchPublicIds = jdbcTemplate.queryForList("SELECT public_id FROM matches ORDER BY id ASC LIMIT 10", String.class);
        if (matchPublicIds.isEmpty()) {
            List<Long> teamIds = jdbcTemplate.queryForList("SELECT id FROM teams LIMIT 2", Long.class);
            long now = System.currentTimeMillis();
            for (int i = 0; i < 10; i++) {
                String mId = "match_seed_hl_" + now + "_" + i;
                jdbcTemplate.update(
                        "INSERT INTO matches (public_id, tournament_id, team1_id, team2_id, scheduled_at, overs, status, created_at, updated_at) " +
                        "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, 20, 'COMPLETED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                        mId, tournamentId, teamIds.get(0), teamIds.get(1)
                );
                matchPublicIds.add(mId);
            }
        }

        // 3. Pre-seed highlights for matches
        List<String> seededHighlightIds = new ArrayList<>();
        long runId = System.currentTimeMillis();
        for (int i = 0; i < matchPublicIds.size(); i++) {
            String matchPId = matchPublicIds.get(i);
            Long matchPk = jdbcTemplate.queryForObject("SELECT id FROM matches WHERE public_id = ?", Long.class, matchPId);
            String hlId = "hl_seed_" + runId + "_" + i;

            jdbcTemplate.update(
                    "INSERT INTO match_ai_highlights (public_id, match_id, tournament_id, type, title, thumbnail_url, share_card_url, share_link, video_clip_url, status, created_at, updated_at) " +
                    "VALUES (?, ?, ?, 'TOP_PERFORMER', 'Rahul Patel 94 off 48 balls " + i + "', 'https://cdn.cricauction.app/highlights/seed.jpg', 'https://cdn.cricauction.app/highlights/card.png', 'https://cricauction.app/highlights/" + hlId + "', 'https://cdn.cricauction.app/clips/seed.mp4', 'COMPLETED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                    "ON CONFLICT (public_id) DO NOTHING",
                    hlId, matchPk, tournamentId
            );
            seededHighlightIds.add(hlId);
        }

        // 4. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> generateLatencies = new CopyOnWriteArrayList<>();
        List<Long> getHighlightsLatencies = new CopyOnWriteArrayList<>();
        List<Long> shareUrlLatencies = new CopyOnWriteArrayList<>();
        List<Long> shareCardLatencies = new CopyOnWriteArrayList<>();
        List<Long> tournamentReelLatencies = new CopyOnWriteArrayList<>();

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
                        String defaultMatchId = matchPublicIds.get(opIndex % matchPublicIds.size());
                        String defaultHlId = seededHighlightIds.get(opIndex % seededHighlightIds.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Generate AI Highlight Job (API 134) - 1,000 Ops
                                GenerateHighlightRequest req = GenerateHighlightRequest.builder()
                                        .types(List.of("TOP_PERFORMANCES", "SIX_SIXES"))
                                        .build();
                                var res = highlightsService.generateMatchHighlight(user, defaultMatchId, req);
                                assertNotNull(res.getJobId());
                                assertEquals("PROCESSING", res.getStatus());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                generateLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Get Generated Match Highlights (API 135) - 1,000 Ops
                                var res = highlightsService.getMatchHighlights(defaultMatchId);
                                assertNotNull(res.getHighlights());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                getHighlightsLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Share Highlight URL (API 136) - 1,000 Ops
                                ShareHighlightRequest req = ShareHighlightRequest.builder().platform("whatsapp").build();
                                var res = highlightsService.shareHighlight(user, defaultHlId, req);
                                assertNotNull(res.getShareUrl());
                                assertNotNull(res.getShareText());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                shareUrlLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Player Performance Share Card (API 137) - 1,000 Ops
                                var res = highlightsService.getPlayerShareCard("usr_" + user.getId(), defaultMatchId);
                                assertNotNull(res.getShareCardUrl());
                                assertNotNull(res.getDeepLink());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                shareCardLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Tournament Highlights Reel (API 138) - 1,000 Ops
                                var res = highlightsService.getTournamentHighlights(tournamentPublicId);
                                assertNotNull(res.getHighlights());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                tournamentReelLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent Highlights op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 highlights tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent highlights operations...");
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
            log.info("BENCHMARK COMPLETED: 5,000 Concurrent Operations Module 19 AI Highlights & Sharing");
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
            log.info("Generate Highlights (1k ops): Avg = {} ms", String.format("%.2f", generateLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Get Highlights (1k ops):      Avg = {} ms", String.format("%.2f", getHighlightsLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Share URL (1k ops):           Avg = {} ms", String.format("%.2f", shareUrlLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Share Card (1k ops):          Avg = {} ms", String.format("%.2f", shareCardLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Tournament Reel (1k ops):     Avg = {} ms", String.format("%.2f", tournamentReelLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("================================================================================");
        }
    }
}
