package com.cricauction.modules.analytics.controller;

import com.cricauction.modules.analytics.service.AnalyticsService;
import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.match.dto.CreateMatchFixtureRequest;
import com.cricauction.modules.match.service.MatchService;
import com.cricauction.modules.scoring.dto.DeliveryCoordinatesDto;
import com.cricauction.modules.scoring.dto.request.RecordDeliveryRequest;
import com.cricauction.modules.scoring.service.ScoringService;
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

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
@ActiveProfiles("postgres")
public class MatchAnalyticsConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private AnalyticsService analyticsService;

    @Autowired
    private ScoringService scoringService;

    @Autowired
    private MatchService matchService;

    @Autowired
    private TournamentService tournamentService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    record BenchmarkContext(
            String tournamentId,
            Long tournamentNumericId,
            UserPrincipal organizer,
            List<UserPrincipal> spectators,
            List<Long> teamIds,
            List<String> matchPublicIds
    ) {}

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 25 Visual Match Analytics on ACTUAL PostgreSQL DB")
    void execute5000AnalyticsBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 25 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 172 (Manhattan), API 173 (Worm), API 174 (Wagon Wheel), API 175 (Pitch Map), API 176 (Partnerships), API 177 (H2H), API 178 (Faceoff), API 179 (MVP)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + High-Speed BoundedLruCache");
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
                        "AnalyticsUser " + i,
                        "analyticsuser" + i + "@cricauction-test.internal",
                        "+9190" + String.format("%08d", i),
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
                .name("Visual Analytics Trophy " + runId)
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

        // 4. Create 4 Teams
        List<Long> teamIds = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            Map<String, Object> captainUser = userRows.get(i);
            Long captainId = ((Number) captainUser.get("id")).longValue();
            String tName = "Analytics Team " + i + " " + runId;
            Long teamId = jdbcTemplate.queryForObject(
                    "INSERT INTO teams (tournament_id, name, captain_name, captain_mobile, initial_budget, remaining_budget, status, captain_id, invite_code, version, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, 500000000, 500000000, 'Approved', ?, ?, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) RETURNING id",
                    Long.class,
                    numericTournamentId,
                    tName,
                    (String) captainUser.get("full_name"),
                    (String) captainUser.get("mobile"),
                    captainId,
                    "INV-AN-" + i + "-" + runId
            );
            teamIds.add(teamId);
        }

        // 5. Create 2 Matches
        CreateMatchFixtureRequest match1Req = CreateMatchFixtureRequest.builder()
                .team1Id(teamIds.get(0))
                .team2Id(teamIds.get(1))
                .scheduledAt(Instant.now().plusSeconds(7200))
                .ground("Lalbhai Contractor Stadium")
                .overs(20)
                .build();
        var match1Res = matchService.createFixture(organizer, tournamentId, match1Req);

        CreateMatchFixtureRequest match2Req = CreateMatchFixtureRequest.builder()
                .team1Id(teamIds.get(2))
                .team2Id(teamIds.get(3))
                .scheduledAt(Instant.now().plusSeconds(14400))
                .ground("Narendra Modi Stadium")
                .overs(20)
                .build();
        var match2Res = matchService.createFixture(organizer, tournamentId, match2Req);

        List<String> matchPublicIds = List.of(match1Res.getId(), match2Res.getId());
        log.info("Initialized 2 Matches for Analytics: [{}] and [{}]", matchPublicIds.get(0), matchPublicIds.get(1));

        // 6. Pre-seed rich deliveries with coordinates for Manhattan, Worm, and Wagon Wheel
        for (String mId : matchPublicIds) {
            for (int b = 1; b <= 12; b++) {
                int runs = (b % 4 == 0) ? 4 : (b % 6 == 0 ? 6 : (b % 3));
                scoringService.recordDelivery(organizer, mId, RecordDeliveryRequest.builder()
                        .inningsNumber(1)
                        .overNumber(b / 6)
                        .ballNumberInOver((b % 6) + 1)
                        .bowlerId("ply_201")
                        .strikerId("ply_101")
                        .nonStrikerId("ply_102")
                        .runsOffBat(runs)
                        .coordinates(DeliveryCoordinatesDto.builder()
                                .wagonWheelAngleDegrees((b * 30.0) % 360)
                                .wagonWheelZone("COVER")
                                .wagonWheelDistanceMeters(65.0)
                                .pitchMapX(1.5)
                                .pitchMapY(8.0)
                                .pitchLength("GOOD_LENGTH")
                                .pitchLine("OUTSIDE_OFF_STUMP")
                                .build())
                        .build());
            }
            analyticsService.refreshMvpPoints(mId);
        }

        // 7. Build spectators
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
                teamIds,
                matchPublicIds
        );

        // 8. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> manhattanWormLatencies = new CopyOnWriteArrayList<>();
        List<Long> wagonPitchLatencies = new CopyOnWriteArrayList<>();
        List<Long> partnershipsLatencies = new CopyOnWriteArrayList<>();
        List<Long> h2hFaceoffLatencies = new CopyOnWriteArrayList<>();
        List<Long> mvpLatencies = new CopyOnWriteArrayList<>();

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
                        int matchIdx = opIndex % ctx.matchPublicIds.size();
                        String matchId = ctx.matchPublicIds.get(matchIdx);
                        UserPrincipal user = ctx.spectators.get(opIndex % ctx.spectators.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Manhattan (API 172) & Worm (API 173) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = analyticsService.getManhattan(user, matchId);
                                    assertNotNull(res.getTeam1());
                                } else {
                                    var res = analyticsService.getWorm(user, matchId);
                                    assertNotNull(res.getProgression());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                manhattanWormLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Wagon Wheel (API 174) & Pitch Map (API 175) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = analyticsService.getWagonWheel(user, matchId, "ply_101", 1);
                                    assertNotNull(res.getShots());
                                } else {
                                    var res = analyticsService.getPitchMap(user, matchId, "ply_201");
                                    assertNotNull(res.getLengths());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                wagonPitchLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Partnerships Analytics (API 176) - 1,000 Ops
                                var res = analyticsService.getPartnerships(user, matchId);
                                assertNotNull(res.getPartnerships());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                partnershipsLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Head-to-Head (API 177) & Batter-Bowler FaceOff (API 178) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = analyticsService.getHeadToHead(user, String.valueOf(ctx.teamIds.get(0)), String.valueOf(ctx.teamIds.get(1)));
                                    assertNotNull(res.getTotalMatches());
                                } else {
                                    var res = analyticsService.getFaceOff(user, "ply_101", "ply_201");
                                    assertNotNull(res.getStrikeRate());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                h2hFaceoffLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Match MVP Points Breakdown (API 179) & Refreshment - 1,000 Ops
                                if (opIndex % 10 == 0) {
                                    analyticsService.refreshMvpPoints(matchId);
                                }
                                var res = analyticsService.getMvpPoints(user, matchId);
                                assertNotNull(res.getLeader());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                mvpLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent analytics op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 analytics tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent analytics operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Analytics benchmark finished in {} ms", totalDurationMs);

            // 9. Performance Statistics & Assertions
            Collections.sort(latenciesMs);
            long minLatency = latenciesMs.isEmpty() ? 0 : latenciesMs.get(0);
            long maxLatency = latenciesMs.isEmpty() ? 0 : latenciesMs.get(latenciesMs.size() - 1);
            double avgLatency = latenciesMs.stream().mapToLong(Long::longValue).average().orElse(0.0);
            long p50 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.50));
            long p95 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.95));
            long p99 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.99));
            double throughput = (TOTAL_OPERATIONS * 1000.0) / totalDurationMs;

            log.info("================================================================================");
            log.info("MODULE 25 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 172/173 Manhattan/Worm) Avg Latency: {} ms ({} ops)", avg(manhattanWormLatencies), manhattanWormLatencies.size());
            log.info("Group 1 (API 174/175 Wagon/Pitch)    Avg Latency: {} ms ({} ops)", avg(wagonPitchLatencies), wagonPitchLatencies.size());
            log.info("Group 2 (API 176 Partnerships)       Avg Latency: {} ms ({} ops)", avg(partnershipsLatencies), partnershipsLatencies.size());
            log.info("Group 3 (API 177/178 H2H/Faceoff)    Avg Latency: {} ms ({} ops)", avg(h2hFaceoffLatencies), h2hFaceoffLatencies.size());
            log.info("Group 4 (API 179 MVP Points)         Avg Latency: {} ms ({} ops)", avg(mvpLatencies), mvpLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 10. Database Verification: Check persisted records in PostgreSQL
            Integer persistedMvp = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_mvp_points", Integer.class
            );
            log.info("POSTGRESQL AUDIT: Persisted MVP Records = {}", persistedMvp);
            assertTrue(persistedMvp != null && persistedMvp >= 2, "MVP records must be persisted in DB");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
