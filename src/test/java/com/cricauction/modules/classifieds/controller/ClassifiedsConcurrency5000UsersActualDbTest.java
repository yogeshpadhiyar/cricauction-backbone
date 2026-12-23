package com.cricauction.modules.classifieds.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.classifieds.dto.request.*;
import com.cricauction.modules.classifieds.service.ClassifiedsService;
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
public class ClassifiedsConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private ClassifiedsService classifiedsService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 14 Community Classifieds on ACTUAL PostgreSQL DB")
    void execute5000ClassifiedsBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 14 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 92 (Create), API 93 (List Feed), API 94 (Detail), API 95 (Respond), API 96 (My Posts), API 97 (Responses), API 98 (Update), API 100 (Report), API 101 (Stats), API 102 (Boost), API 103 (Nearby)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Atomic Counter Increments + BoundedLruCache");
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
                        "ClassifiedUser " + i,
                        "classifieduser" + i + "@cricauction-test.internal",
                        "+9178" + String.format("%08d", i),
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

        // 3. Pre-seed 5 Classifieds Posts
        List<String> postPublicIds = new ArrayList<>();
        long runId = System.currentTimeMillis();
        for (int i = 0; i < 5; i++) {
            UserPrincipal author = users.get(i % users.size());
            String pId = "clf_" + runId + "_" + i;
            jdbcTemplate.update(
                    "INSERT INTO classifieds_posts (public_id, user_id, post_type, title, description, city, state, format, player_role, status, responses_count, is_featured, created_at, updated_at) " +
                    "VALUES (?, ?, 'PLAYER_LOOKING_FOR_TEAM', 'Opening Batsman Surat " + i + "', 'Ready for weekend matches', 'Surat', 'Gujarat', 'T20', 'Batsman', 'ACTIVE', 0, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                    "ON CONFLICT (public_id) DO NOTHING",
                    pId, author.getId()
            );
            postPublicIds.add(pId);
        }

        // 4. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> createLatencies = new CopyOnWriteArrayList<>();
        List<Long> feedDetailLatencies = new CopyOnWriteArrayList<>();
        List<Long> respondLatencies = new CopyOnWriteArrayList<>();
        List<Long> myNearbyLatencies = new CopyOnWriteArrayList<>();
        List<Long> adminBoostLatencies = new CopyOnWriteArrayList<>();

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
                        String defaultPostId = postPublicIds.get(opIndex % postPublicIds.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Create Post (API 92) - 1,000 Ops
                                CreateClassifiedsPostRequest req = CreateClassifiedsPostRequest.builder()
                                        .type((opIndex % 2 == 0) ? "PLAYER_LOOKING_FOR_TEAM" : "TEAM_LOOKING_FOR_PLAYER")
                                        .title("Cricket Post " + opIndex)
                                        .description("Looking for cricket opportunities in Surat.")
                                        .city("Surat")
                                        .format("T20")
                                        .playerRole("Batsman")
                                        .build();
                                var res = classifiedsService.createPost(user, req);
                                assertNotNull(res.getPostId());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                createLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Feed (API 93) & Detail (API 94) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = classifiedsService.listPosts(null, "Surat", null, "T20", null, 1, 20);
                                    assertNotNull(res.getItems());
                                } else {
                                    var res = classifiedsService.getPostDetail(defaultPostId);
                                    assertNotNull(res.getTitle());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                feedDetailLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Respond (API 95) & Responses (API 97) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    RespondClassifiedsRequest req = RespondClassifiedsRequest.builder()
                                            .message("Hi, I'm interested in joining your team! " + opIndex)
                                            .build();
                                    var res = classifiedsService.respondToPost(user, defaultPostId, req);
                                    assertNotNull(res.getResponseId());
                                } else {
                                    // Author checks responses
                                    UserPrincipal author = users.get((opIndex % postPublicIds.size()) % users.size());
                                    var res = classifiedsService.listResponses(author, defaultPostId);
                                    assertNotNull(res.getResponses());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                respondLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: My Posts (API 96) & Nearby (API 103) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = classifiedsService.listMyPosts(user, "ACTIVE", 1, 10);
                                    assertNotNull(res.getItems());
                                } else {
                                    var res = classifiedsService.getNearbyClassifieds(21.1702, 72.8311, 30.0, null, 1, 20);
                                    assertNotNull(res.getItems());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                myNearbyLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Report (API 100), Admin Stats (API 101), Boost (API 102) - 1,000 Ops
                                int sub = opIndex % 3;
                                if (sub == 0) {
                                    ReportClassifiedsRequest req = ReportClassifiedsRequest.builder()
                                            .reason("SPAM")
                                            .description("Duplicate post test")
                                            .build();
                                    classifiedsService.reportPost(user, defaultPostId, req);
                                } else if (sub == 1) {
                                    var stats = classifiedsService.getAdminStats();
                                    assertNotNull(stats.getTotalActivePosts());
                                } else {
                                    UserPrincipal author = users.get((opIndex % postPublicIds.size()) % users.size());
                                    BoostClassifiedsRequest req = BoostClassifiedsRequest.builder()
                                            .durationDays(7)
                                            .targetScope("city")
                                            .build();
                                    var boostRes = classifiedsService.boostPost(author, defaultPostId, req);
                                    assertNotNull(boostRes.getBoostedUntil());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                adminBoostLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent classifieds op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 classifieds tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent classifieds operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Classifieds benchmark finished in {} ms", totalDurationMs);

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
            log.info("MODULE 14 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 92 Create Post)       Avg Latency: {} ms ({} ops)", avg(createLatencies), createLatencies.size());
            log.info("Group 1 (API 93/94 Feed/Detail)    Avg Latency: {} ms ({} ops)", avg(feedDetailLatencies), feedDetailLatencies.size());
            log.info("Group 2 (API 95/97 Responses)      Avg Latency: {} ms ({} ops)", avg(respondLatencies), respondLatencies.size());
            log.info("Group 3 (API 96/103 My/Nearby)     Avg Latency: {} ms ({} ops)", avg(myNearbyLatencies), myNearbyLatencies.size());
            log.info("Group 4 (API 100/101/102 Boost)    Avg Latency: {} ms ({} ops)", avg(adminBoostLatencies), adminBoostLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 6. Database Verification: Check persisted records in PostgreSQL
            Integer persistedPosts = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM classifieds_posts", Integer.class
            );
            Integer persistedResponses = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM classifieds_responses", Integer.class
            );
            Integer persistedReports = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM classifieds_reports", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Classifieds Posts = {}", persistedPosts);
            log.info("POSTGRESQL AUDIT: Persisted Classifieds Responses = {}", persistedResponses);
            log.info("POSTGRESQL AUDIT: Persisted Abuse Reports = {}", persistedReports);

            assertTrue(persistedPosts != null && persistedPosts >= 1000, "Created posts must be persisted");
            assertTrue(persistedResponses != null && persistedResponses >= 500, "Responses must be persisted");
            assertTrue(persistedReports != null && persistedReports >= 100, "Reports must be persisted");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
