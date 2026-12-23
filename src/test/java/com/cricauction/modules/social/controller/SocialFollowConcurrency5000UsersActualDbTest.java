package com.cricauction.modules.social.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.social.dto.request.AddCommentRequest;
import com.cricauction.modules.social.dto.request.FollowUserRequest;
import com.cricauction.modules.social.service.SocialService;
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
public class SocialFollowConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private SocialService socialService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    record BenchmarkContext(
            List<UserPrincipal> users,
            List<String> feedPublicIds
    ) {}

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 10 Social Follow & Feed on ACTUAL PostgreSQL DB")
    void execute5000SocialBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 10 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 63 (Follow), API 64 (Unfollow), API 65 (Followers), API 66 (Following), API 67 (Feed), API 68 (Cheer), API 69 (Uncheer), API 70 (Comment), API 71 (List Comments), API 72 (Public Profile)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Atomic Counters + BoundedLruCache");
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
                        "SocialUser " + i,
                        "socialuser" + i + "@cricauction-test.internal",
                        "+9182" + String.format("%08d", i),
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

        // 3. Pre-publish 5 Activity Feed Posts
        long runId = System.currentTimeMillis();
        List<String> feedPublicIds = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            UserPrincipal author = users.get(i % users.size());
            String pId = "feed_" + runId + "_" + i;
            String contentJson = String.format("{\"title\":\"%s scored 84* runs!\",\"subtitle\":\"Surat Premier League 2026\",\"matchId\":\"match_0%d\"}",
                    author.getFullName(), i + 1);

            jdbcTemplate.update(
                    "INSERT INTO activity_feed (public_id, user_id, activity_type, content_json, cheers_count, comments_count, is_public, created_at, updated_at) " +
                    "VALUES (?, ?, 'MATCH_PERFORMANCE', ?, 0, 0, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                    "ON CONFLICT (public_id) DO NOTHING",
                    pId, author.getId(), contentJson
            );
            feedPublicIds.add(pId);
        }

        // Pre-seed some follow connections
        for (int i = 0; i < 20; i++) {
            UserPrincipal follower = users.get(i);
            UserPrincipal following = users.get((i + 1) % users.size());
            jdbcTemplate.update(
                    "INSERT INTO user_follows (follower_id, following_id, created_at) VALUES (?, ?, CURRENT_TIMESTAMP) ON CONFLICT DO NOTHING",
                    follower.getId(), following.getId()
            );
        }

        BenchmarkContext ctx = new BenchmarkContext(users, feedPublicIds);

        // 4. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> followLatencies = new CopyOnWriteArrayList<>();
        List<Long> followListLatencies = new CopyOnWriteArrayList<>();
        List<Long> feedLatencies = new CopyOnWriteArrayList<>();
        List<Long> cheerLatencies = new CopyOnWriteArrayList<>();
        List<Long> commentProfileLatencies = new CopyOnWriteArrayList<>();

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
                        UserPrincipal user = ctx.users.get(opIndex % ctx.users.size());
                        UserPrincipal target = ctx.users.get((opIndex + 1) % ctx.users.size());
                        String feedId = ctx.feedPublicIds.get(opIndex % ctx.feedPublicIds.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Follow (API 63) & Unfollow (API 64) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    FollowUserRequest req = FollowUserRequest.builder()
                                            .targetUserId("usr_" + target.getId())
                                            .build();
                                    var res = socialService.followUser(user, req);
                                    assertNotNull(res.getFollowedUserId());
                                    assertTrue(res.getIsFollowing());
                                } else {
                                    var res = socialService.unfollowUser(user, "usr_" + target.getId());
                                    assertNotNull(res.getFollowedUserId());
                                    assertFalse(res.getIsFollowing());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                followLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Followers (API 65) & Following (API 66) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = socialService.getFollowers(user, 1, 20, null);
                                    assertNotNull(res.getItems());
                                } else {
                                    var res = socialService.getFollowing(user, 1, 20, null);
                                    assertNotNull(res.getItems());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                followListLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Activity Feed (API 67) - 1,000 Ops
                                String type = (opIndex % 3 == 0) ? "all" : "match";
                                var res = socialService.getActivityFeed(user, 1, 20, type);
                                assertNotNull(res.getItems());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                feedLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Cheer (API 68) & Uncheer (API 69) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = socialService.cheerFeed(user, feedId);
                                    assertNotNull(res.getCheersCount());
                                } else {
                                    var res = socialService.uncheerFeed(user, feedId);
                                    assertNotNull(res.getCheersCount());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                cheerLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Comment (API 70), List Comments (API 71), Public Profile (API 72) - 1,000 Ops
                                int sub = opIndex % 3;
                                if (sub == 0) {
                                    AddCommentRequest req = AddCommentRequest.builder()
                                            .text("Super shot! " + opIndex)
                                            .build();
                                    var res = socialService.addComment(user, feedId, req);
                                    assertNotNull(res.getCommentId());
                                } else if (sub == 1) {
                                    var res = socialService.getComments(feedId, 1, 20);
                                    assertNotNull(res.getItems());
                                } else {
                                    var res = socialService.getPublicProfile(user, "usr_" + target.getId());
                                    assertNotNull(res.getFullName());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                commentProfileLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent social op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 social tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent social operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Social benchmark finished in {} ms", totalDurationMs);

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
            log.info("MODULE 10 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 63/64 Follow/Unfollow) Avg Latency: {} ms ({} ops)", avg(followLatencies), followLatencies.size());
            log.info("Group 1 (API 65/66 Followers/Following) Avg Latency: {} ms ({} ops)", avg(followListLatencies), followListLatencies.size());
            log.info("Group 2 (API 67 Home Feed)          Avg Latency: {} ms ({} ops)", avg(feedLatencies), feedLatencies.size());
            log.info("Group 3 (API 68/69 Cheer/Uncheer)   Avg Latency: {} ms ({} ops)", avg(cheerLatencies), cheerLatencies.size());
            log.info("Group 4 (API 70/71/72 Comment/Prof) Avg Latency: {} ms ({} ops)", avg(commentProfileLatencies), commentProfileLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 6. Database Verification: Check persisted records in PostgreSQL
            Integer persistedFollows = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM user_follows", Integer.class
            );
            Integer persistedFeeds = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM activity_feed", Integer.class
            );
            Integer persistedComments = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM feed_comments", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted User Follows = {}", persistedFollows);
            log.info("POSTGRESQL AUDIT: Persisted Feed Posts = {}", persistedFeeds);
            log.info("POSTGRESQL AUDIT: Persisted Feed Comments = {}", persistedComments);

            assertTrue(persistedFollows != null && persistedFollows >= 1, "Follows must be persisted");
            assertTrue(persistedFeeds != null && persistedFeeds >= 5, "Feeds must be persisted");
            assertTrue(persistedComments != null && persistedComments >= 10, "Comments must be persisted");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
