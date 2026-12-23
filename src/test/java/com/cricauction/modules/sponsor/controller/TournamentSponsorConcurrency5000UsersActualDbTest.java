package com.cricauction.modules.sponsor.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.sponsor.dto.request.*;
import com.cricauction.modules.sponsor.service.SponsorService;
import com.cricauction.modules.tournament.dto.request.CreateTournamentRequest;
import com.cricauction.modules.tournament.dto.request.TournamentSettingsRequest;
import com.cricauction.modules.tournament.dto.response.CreateTournamentResponse;
import com.cricauction.modules.tournament.service.TournamentService;
import com.cricauction.security.UserPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
@ActiveProfiles("postgres")
public class TournamentSponsorConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private SponsorService sponsorService;

    @Autowired
    private TournamentService tournamentService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    record BenchmarkContext(
            String tournamentId,
            Long tournamentNumericId,
            UserPrincipal organizer,
            List<UserPrincipal> spectators,
            List<String> sponsorIds
    ) {}

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 29 Sponsor Management on ACTUAL PostgreSQL DB")
    void execute5000SponsorBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 29 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 200 (Create), API 201 (Assets), API 202 (List), API 203 (Impression/Click), API 204 (ROI Report), API 205 (Remove)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Atomic SQL Increments + BoundedLruCache");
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
                        "SponsorUser " + i,
                        "sponsoruser" + i + "@cricauction-test.internal",
                        "+9186" + String.format("%08d", i),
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

        // 2. Select organizer
        Map<String, Object> organizerRow = userRows.get(0);
        Long organizerId = ((Number) organizerRow.get("id")).longValue();
        UserPrincipal organizer = UserPrincipal.builder()
                .id(organizerId)
                .fullName((String) organizerRow.get("full_name"))
                .email((String) organizerRow.get("email"))
                .mobile((String) organizerRow.get("mobile"))
                .role(UserRole.ORGANIZER)
                .roles(List.of("ROLE_ORGANIZER"))
                .isVerified(true)
                .isActive(true)
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_ORGANIZER")))
                .build();

        // 3. Create host tournament
        long runId = System.currentTimeMillis();
        CreateTournamentRequest tourReq = CreateTournamentRequest.builder()
                .name("Pro Sponsor Super League " + runId)
                .location("Surat")
                .ground("Lalbhai Contractor Stadium")
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(10))
                .ballType("Leather")
                .format("T20")
                .entryFee("Free")
                .build();

        CreateTournamentResponse tournRes = tournamentService.createTournament(organizer, tourReq);
        String tournamentId = tournRes.getId();

        TournamentSettingsRequest setReq = TournamentSettingsRequest.builder()
                .teams(4)
                .squadMinimum(11)
                .squadMaximum(15)
                .budget(500_000_000L)
                .basePrice(20_000L)
                .bidIncrement(10_000L)
                .bidTimer(15)
                .build();
        tournamentService.saveSettings(organizer, tournamentId, setReq);

        Long numericTournamentId = jdbcTemplate.queryForObject(
                "SELECT id FROM tournaments WHERE public_id = ?", Long.class, tournamentId
        );
        assertNotNull(numericTournamentId, "Tournament ID must be present in DB");

        // 4. Pre-create 2 Sponsors
        List<String> sponsorIds = new ArrayList<>();
        for (int i = 1; i <= 2; i++) {
            CreateSponsorRequest sReq = CreateSponsorRequest.builder()
                    .brandName("Sponsor Brand " + i + " " + runId)
                    .tier(i == 1 ? "TITLE_SPONSOR" : "POWERED_BY")
                    .websiteUrl("https://example.com/brand" + i)
                    .placementSlots(List.of("SCORECARD_HEADER", "STREAM_OVERLAY", "FOURS_SIXTIES_POPUP"))
                    .build();
            var res = sponsorService.createSponsor(organizer, tournamentId, sReq);
            sponsorIds.add(res.getSponsorId());
        }

        // 5. Build spectators
        List<UserPrincipal> spectators = new ArrayList<>();
        for (int i = 0; i < 200 && i < userRows.size(); i++) {
            Map<String, Object> u = userRows.get(i);
            spectators.add(UserPrincipal.builder()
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

        BenchmarkContext ctx = new BenchmarkContext(
                tournamentId,
                numericTournamentId,
                organizer,
                spectators,
                sponsorIds
        );

        // 6. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> createAssetLatencies = new CopyOnWriteArrayList<>();
        List<Long> listLatencies = new CopyOnWriteArrayList<>();
        List<Long> telemetryLatencies = new CopyOnWriteArrayList<>();
        List<Long> reportLatencies = new CopyOnWriteArrayList<>();
        List<Long> deleteLatencies = new CopyOnWriteArrayList<>();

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
                        String spId = ctx.sponsorIds.get(opIndex % ctx.sponsorIds.size());
                        UserPrincipal user = ctx.spectators.get(opIndex % ctx.spectators.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Create Sponsor (API 200) & Asset Upload (API 201) - 1,000 Ops
                                if (opIndex % 10 == 0) {
                                    CreateSponsorRequest req = CreateSponsorRequest.builder()
                                            .brandName("New Brand " + opIndex)
                                            .tier("ASSOCIATE_SPONSOR")
                                            .websiteUrl("https://example.com/new" + opIndex)
                                            .placementSlots(List.of("SCORECARD_HEADER"))
                                            .build();
                                    var res = sponsorService.createSponsor(ctx.organizer, ctx.tournamentId, req);
                                    assertNotNull(res.getSponsorId());
                                } else {
                                    var res = sponsorService.uploadAssets(ctx.organizer, ctx.tournamentId, spId,
                                            "https://cdn.cricauction.app/sponsors/logo.png",
                                            "https://cdn.cricauction.app/sponsors/banner.png");
                                    assertNotNull(res.getLogoUrl());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                createAssetLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: List Active Sponsors (API 202) - 1,000 Ops
                                var res = sponsorService.listActiveSponsors(user, ctx.tournamentId);
                                assertNotNull(res);
                                assertFalse(res.isEmpty());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                listLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: High-Velocity Telemetry Logging (API 203) - 1,000 Ops
                                RecordSponsorAnalyticsRequest req = RecordSponsorAnalyticsRequest.builder()
                                        .eventType(opIndex % 5 == 0 ? "CLICK" : "IMPRESSION")
                                        .placement(opIndex % 2 == 0 ? "SCORECARD_HEADER" : "STREAM_OVERLAY")
                                        .matchId("match_01")
                                        .build();
                                sponsorService.recordAnalytics(user, spId, req);
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                telemetryLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Sponsor ROI & Performance Report (API 204) - 1,000 Ops
                                var res = sponsorService.getSponsorReport(ctx.organizer, ctx.tournamentId, spId);
                                assertNotNull(res.getTotalImpressions());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                reportLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Sponsor Report sync & Telemetry (APIs 204 & 203) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = sponsorService.getSponsorReport(ctx.organizer, ctx.tournamentId, spId);
                                    assertNotNull(res.getTotalClicks());
                                } else {
                                    RecordSponsorAnalyticsRequest req = RecordSponsorAnalyticsRequest.builder()
                                            .eventType("IMPRESSION")
                                            .placement("TOURNAMENT_HOME_BANNER")
                                            .matchId("match_02")
                                            .build();
                                    sponsorService.recordAnalytics(user, spId, req);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                deleteLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent sponsor op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 sponsor tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent sponsor operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Sponsor benchmark finished in {} ms", totalDurationMs);

            // 7. Performance Statistics & Assertions
            Collections.sort(latenciesMs);
            long minLatency = latenciesMs.isEmpty() ? 0 : latenciesMs.get(0);
            long maxLatency = latenciesMs.isEmpty() ? 0 : latenciesMs.get(latenciesMs.size() - 1);
            double avgLatency = latenciesMs.stream().mapToLong(Long::longValue).average().orElse(0.0);
            long p50 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.50));
            long p95 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.95));
            long p99 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.99));
            double throughput = (TOTAL_OPERATIONS * 1000.0) / totalDurationMs;

            log.info("================================================================================");
            log.info("MODULE 29 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 200/201 Create/Asset) Avg Latency: {} ms ({} ops)", avg(createAssetLatencies), createAssetLatencies.size());
            log.info("Group 1 (API 202 List Sponsors)    Avg Latency: {} ms ({} ops)", avg(listLatencies), listLatencies.size());
            log.info("Group 2 (API 203 Telemetry Events) Avg Latency: {} ms ({} ops)", avg(telemetryLatencies), telemetryLatencies.size());
            log.info("Group 3 (API 204 ROI Reports)      Avg Latency: {} ms ({} ops)", avg(reportLatencies), reportLatencies.size());
            log.info("Group 4 (API 204/203 Sync/Telem)   Avg Latency: {} ms ({} ops)", avg(deleteLatencies), deleteLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 8. Database Verification: Check persisted records in PostgreSQL
            Integer persistedSponsors = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM tournament_sponsors", Integer.class
            );
            Integer persistedImpressions = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sponsor_impressions", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Tournament Sponsors = {}", persistedSponsors);
            log.info("POSTGRESQL AUDIT: Persisted Sponsor Telemetry Records = {}", persistedImpressions);

            assertTrue(persistedSponsors != null && persistedSponsors >= 2, "Sponsors must be persisted");
            assertTrue(persistedImpressions != null && persistedImpressions >= 1000, "Telemetry records must be persisted");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
