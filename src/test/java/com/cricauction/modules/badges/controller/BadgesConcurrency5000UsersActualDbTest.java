package com.cricauction.modules.badges.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.badges.dto.request.EvaluateBadgeRequest;
import com.cricauction.modules.badges.dto.request.SetBadgeShowcaseRequest;
import com.cricauction.modules.badges.service.BadgesService;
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
public class BadgesConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private BadgesService badgesService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 12 Badges & Awards on ACTUAL PostgreSQL DB")
    void execute5000BadgesBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 12 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 81 (Catalog), API 82 (My Badges), API 83 (User Badges), API 84 (Showcase), API 85 (Evaluate/Award), API 86 (Awards)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Atomic Increments + BoundedLruCache");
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
                        "BadgeUser " + i,
                        "badgeuser" + i + "@cricauction-test.internal",
                        "+9180" + String.format("%08d", i),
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

        // 3. Pre-award some badges to test users
        for (int i = 0; i < 20; i++) {
            UserPrincipal u = users.get(i);
            jdbcTemplate.update(
                    "INSERT INTO user_badges (user_id, badge_id, trigger_context, is_showcased, earned_at) " +
                    "VALUES (?, 'badge_iron_man', 'Platform veteran', true, CURRENT_TIMESTAMP) ON CONFLICT DO NOTHING",
                    u.getId()
            );
        }

        // 4. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> catalogLatencies = new CopyOnWriteArrayList<>();
        List<Long> myBadgesLatencies = new CopyOnWriteArrayList<>();
        List<Long> userBadgesLatencies = new CopyOnWriteArrayList<>();
        List<Long> showcaseLatencies = new CopyOnWriteArrayList<>();
        List<Long> evalAwardsLatencies = new CopyOnWriteArrayList<>();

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
                        UserPrincipal other = users.get((opIndex + 1) % users.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: List All Badges (API 81) - 1,000 Ops
                                String cat = switch (opIndex % 4) {
                                    case 0 -> "batting";
                                    case 1 -> "bowling";
                                    case 2 -> "auction";
                                    default -> null;
                                };
                                var res = badgesService.listBadges(cat);
                                assertNotNull(res);
                                assertFalse(res.isEmpty());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                catalogLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Get My Earned Badges (API 82) - 1,000 Ops
                                var res = badgesService.getMyBadges(user);
                                assertNotNull(res.getBadges());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                myBadgesLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Get Another User's Badges (API 83) - 1,000 Ops
                                var res = badgesService.getUserBadges(user, "usr_" + other.getId());
                                assertNotNull(res.getBadges());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                userBadgesLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Set Badge Showcase (API 84) - 1,000 Ops
                                SetBadgeShowcaseRequest req = SetBadgeShowcaseRequest.builder()
                                        .showcasedBadgeIds(List.of("badge_century_king", "badge_iron_man"))
                                        .build();
                                var res = badgesService.setShowcase(user, req);
                                assertNotNull(res.getShowcasedBadges());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                showcaseLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Trigger Evaluation (API 85) & Get Awards (API 86) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    EvaluateBadgeRequest req = EvaluateBadgeRequest.builder()
                                            .userId("usr_" + user.getId())
                                            .event("MATCH_COMPLETED")
                                            .context(Map.of("runs", 102, "matchId", "match_01"))
                                            .build();
                                    var res = badgesService.evaluateAndAward(req);
                                    assertNotNull(res.getTotalBadgesNow());
                                } else {
                                    var res = badgesService.getAwards(user, "monthly", "city", "Surat");
                                    assertNotNull(res.getAwards());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                evalAwardsLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent badges op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 badges tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent badges operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Badges benchmark finished in {} ms", totalDurationMs);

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
            log.info("MODULE 12 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 81 Catalog)          Avg Latency: {} ms ({} ops)", avg(catalogLatencies), catalogLatencies.size());
            log.info("Group 1 (API 82 My Badges)        Avg Latency: {} ms ({} ops)", avg(myBadgesLatencies), myBadgesLatencies.size());
            log.info("Group 2 (API 83 User Badges)      Avg Latency: {} ms ({} ops)", avg(userBadgesLatencies), userBadgesLatencies.size());
            log.info("Group 3 (API 84 Set Showcase)     Avg Latency: {} ms ({} ops)", avg(showcaseLatencies), showcaseLatencies.size());
            log.info("Group 4 (API 85/86 Eval/Awards)   Avg Latency: {} ms ({} ops)", avg(evalAwardsLatencies), evalAwardsLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 6. Database Verification: Check persisted records in PostgreSQL
            Integer persistedBadges = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM badges", Integer.class
            );
            Integer persistedUserBadges = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM user_badges", Integer.class
            );
            Integer persistedShowcases = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM badge_showcase", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Badges = {}", persistedBadges);
            log.info("POSTGRESQL AUDIT: Persisted User Badges = {}", persistedUserBadges);
            log.info("POSTGRESQL AUDIT: Persisted Showcase Entries = {}", persistedShowcases);

            assertTrue(persistedBadges != null && persistedBadges >= 5, "Badges must be persisted");
            assertTrue(persistedUserBadges != null && persistedUserBadges >= 10, "User badges must be persisted");
            assertTrue(persistedShowcases != null && persistedShowcases >= 10, "Showcases must be persisted");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
