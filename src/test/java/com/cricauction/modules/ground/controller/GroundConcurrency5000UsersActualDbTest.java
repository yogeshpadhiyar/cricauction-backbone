package com.cricauction.modules.ground.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.ground.dto.request.CreateGroundRequest;
import com.cricauction.modules.ground.dto.request.CreateGroundReviewRequest;
import com.cricauction.modules.ground.dto.request.UpdateGroundRequest;
import com.cricauction.modules.ground.service.GroundService;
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
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
@ActiveProfiles("postgres")
public class GroundConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private GroundService groundService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 15 Ground Directory on ACTUAL PostgreSQL DB")
    void execute5000GroundBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 15 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 104 (Register), API 105 (Search), API 106 (Details), API 107 (Photos), API 108 (Reviews), API 109 (Get Reviews), API 110 (Update)");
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
                        "GroundUser " + i,
                        "grounduser" + i + "@cricauction-test.internal",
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

        // 3. Pre-seed 10 Ground venues
        List<String> groundPublicIds = new ArrayList<>();
        long runId = System.currentTimeMillis();
        for (int i = 0; i < 10; i++) {
            UserPrincipal owner = users.get(i % users.size());
            String gId = "gnd_seed_" + runId + "_" + i;
            jdbcTemplate.update(
                    "INSERT INTO grounds (public_id, owner_id, name, address, city, state, latitude, longitude, " +
                    "pitch_types, facilities, pitch_count, capacity, contact_name, contact_mobile, price_per_hour, " +
                    "available_formats, rating, reviews_count, status, created_at, updated_at) " +
                    "VALUES (?, ?, 'Victory Arena " + i + "', 'Vesu Surat " + i + "', 'Surat', 'Gujarat', 21.1580, 72.8200, " +
                    "'[\"Turf\", \"Matting\"]', '[\"Flood lights\", \"Parking\"]', 2, 500, 'Owner " + i + "', '+919988776655', 2500.00, " +
                    "'[\"T20\", \"T10\", \"Box Cricket\"]', 4.50, 10, 'APPROVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                    "ON CONFLICT (public_id) DO NOTHING",
                    gId, owner.getId()
            );
            groundPublicIds.add(gId);
        }

        // 4. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> registerLatencies = new CopyOnWriteArrayList<>();
        List<Long> searchDetailLatencies = new CopyOnWriteArrayList<>();
        List<Long> reviewLatencies = new CopyOnWriteArrayList<>();
        List<Long> getReviewsLatencies = new CopyOnWriteArrayList<>();
        List<Long> photosUpdateLatencies = new CopyOnWriteArrayList<>();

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
                        String defaultGroundId = groundPublicIds.get(opIndex % groundPublicIds.size());
                        UserPrincipal groundOwner = users.get((opIndex % groundPublicIds.size()) % users.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Register Ground (API 104) - 1,000 Ops
                                CreateGroundRequest req = CreateGroundRequest.builder()
                                        .name("Ground Arena " + opIndex)
                                        .address("VIP Road " + opIndex)
                                        .city("Surat")
                                        .state("Gujarat")
                                        .latitude(new BigDecimal("21.1702"))
                                        .longitude(new BigDecimal("72.8311"))
                                        .pitchTypes(List.of("Turf", "Matting"))
                                        .facilities(List.of("Flood lights", "Changing rooms", "Parking"))
                                        .pitchCount(2)
                                        .capacity(300)
                                        .pricePerHour(new BigDecimal("2000.00"))
                                        .availableFormats(List.of("T20", "T10"))
                                        .photos(List.of("https://cdn.cricauction.app/grounds/initial_" + opIndex + ".jpg"))
                                        .build();
                                var res = groundService.registerGround(user, req);
                                assertNotNull(res.getGroundId());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                registerLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Search Grounds (API 105) & Get Details (API 106) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = groundService.searchGrounds("Surat", "Turf", "T20", null, 1, 10);
                                    assertNotNull(res.getItems());
                                } else {
                                    var res = groundService.getGroundDetails(defaultGroundId);
                                    assertNotNull(res.getName());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                searchDetailLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Rate & Review Ground (API 108) - 1,000 Ops
                                CreateGroundReviewRequest req = CreateGroundReviewRequest.builder()
                                        .rating((opIndex % 5) + 1)
                                        .review("Great turf arena with top facilities! " + opIndex)
                                        .playedAt(LocalDate.now().minusDays(opIndex % 30))
                                        .build();
                                var res = groundService.rateAndReviewGround(user, defaultGroundId, req);
                                assertNotNull(res.getReviewId());
                                assertNotNull(res.getNewAverageRating());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                reviewLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Get Ground Reviews (API 109) - 1,000 Ops
                                var res = groundService.getGroundReviews(defaultGroundId, 1, 10);
                                assertNotNull(res.getItems());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                getReviewsLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Upload Photos (API 107) & Update Ground (API 110) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    List<String> urls = List.of(
                                            "https://cdn.cricauction.app/grounds/" + defaultGroundId + "_photo_" + opIndex + ".jpg"
                                    );
                                    var uploadRes = groundService.uploadPhotos(groundOwner, defaultGroundId, urls);
                                    assertNotNull(uploadRes.getUploadedUrls());
                                } else {
                                    UpdateGroundRequest updateReq = UpdateGroundRequest.builder()
                                            .pricePerHour(new BigDecimal("2600.00"))
                                            .contactMobile("+91990000" + String.format("%04d", opIndex % 10000))
                                            .build();
                                    groundService.updateGround(groundOwner, defaultGroundId, updateReq);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                photosUpdateLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent ground op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 ground tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent ground operations...");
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
            log.info("BENCHMARK COMPLETED: 5,000 Concurrent Operations Module 15 Ground Directory");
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
            log.info("Register Grounds (1k ops):   Avg = {} ms", String.format("%.2f", registerLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Search & Details (1k ops):   Avg = {} ms", String.format("%.2f", searchDetailLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Rate & Reviews (1k ops):     Avg = {} ms", String.format("%.2f", reviewLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Get Reviews (1k ops):        Avg = {} ms", String.format("%.2f", getReviewsLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Photos & Updates (1k ops):   Avg = {} ms", String.format("%.2f", photosUpdateLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("================================================================================");
        }
    }
}
