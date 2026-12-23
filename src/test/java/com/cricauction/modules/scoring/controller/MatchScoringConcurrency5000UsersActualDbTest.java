package com.cricauction.modules.scoring.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.match.dto.CreateMatchFixtureRequest;
import com.cricauction.modules.match.service.MatchService;
import com.cricauction.modules.scoring.dto.DeliveryCoordinatesDto;
import com.cricauction.modules.scoring.dto.DismissalDto;
import com.cricauction.modules.scoring.dto.request.*;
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
public class MatchScoringConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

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
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 23 Professional Scoring Engine on ACTUAL PostgreSQL DB")
    void execute5000ScoringBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 23 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 156 (Delivery), API 157 (Wicket), API 158/159 (Undo/Edit), API 160/162 (Over/Note), API 165 (Live Sync)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Fast State Player Stats + BoundedLruCache");
        log.info("================================================================================");

        // 1. Fetch or self-seed users in PostgreSQL
        List<Map<String, Object>> rawUserRows = jdbcTemplate.queryForList(
                "SELECT id, full_name, email, mobile FROM users ORDER BY id ASC LIMIT 2500"
        );

        if (rawUserRows.size() < 100) {
            log.info("Seeding user accounts into PostgreSQL database for 5,000 benchmark...");
            List<Object[]> userBatch = new ArrayList<>();
            for (int i = rawUserRows.size() + 1; i <= 200; i++) {
                userBatch.add(new Object[]{
                        "ScoringUser " + i,
                        "scoringuser" + i + "@cricauction-test.internal",
                        "+9192" + String.format("%08d", i),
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

        // 3. Create host tournament in PostgreSQL
        long runId = System.currentTimeMillis();
        CreateTournamentRequest tourReq = CreateTournamentRequest.builder()
                .name("Pro Ball Scoring Trophy " + runId)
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
            String tName = "Scoring Team " + i + " " + runId;
            Long teamId = jdbcTemplate.queryForObject(
                    "INSERT INTO teams (tournament_id, name, captain_name, captain_mobile, initial_budget, remaining_budget, status, captain_id, invite_code, version, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, 500000000, 500000000, 'Approved', ?, ?, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) RETURNING id",
                    Long.class,
                    numericTournamentId,
                    tName,
                    (String) captainUser.get("full_name"),
                    (String) captainUser.get("mobile"),
                    captainId,
                    "INV-SC-" + i + "-" + runId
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
        log.info("Initialized 2 Matches for scoring: [{}] and [{}]", matchPublicIds.get(0), matchPublicIds.get(1));

        // 6. Build spectators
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

        // Pre-seed initial delivery per match so undos and edits always have records
        Map<String, String> seededDeliveryIds = new ConcurrentHashMap<>();
        for (String mId : matchPublicIds) {
            RecordDeliveryRequest initReq = RecordDeliveryRequest.builder()
                    .inningsNumber(1)
                    .overNumber(0)
                    .ballNumberInOver(1)
                    .bowlerId("ply_201")
                    .strikerId("ply_101")
                    .nonStrikerId("ply_102")
                    .runsOffBat(1)
                    .build();
            var initRes = scoringService.recordDelivery(organizer, mId, initReq);
            seededDeliveryIds.put(mId, initRes.getDeliveryId());
        }

        // 7. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> deliveryLatencies = new CopyOnWriteArrayList<>();
        List<Long> wicketLatencies = new CopyOnWriteArrayList<>();
        List<Long> overNoteLatencies = new CopyOnWriteArrayList<>();
        List<Long> undoEditLatencies = new CopyOnWriteArrayList<>();
        List<Long> liveSyncLatencies = new CopyOnWriteArrayList<>();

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

                        switch (group) {
                            case 0 -> {
                                // Group 0: Record Delivery with Coordinates (API 156) - 1,000 Ops
                                int over = (opIndex / 6) % 20;
                                int ball = (opIndex % 6) + 1;
                                int runs = (opIndex % 7);
                                boolean boundary = (runs == 4 || runs == 6);
                                String bType = runs == 6 ? "SIX" : (runs == 4 ? "FOUR" : null);

                                RecordDeliveryRequest req = RecordDeliveryRequest.builder()
                                        .inningsNumber(1)
                                        .overNumber(over)
                                        .ballNumberInOver(ball)
                                        .bowlerId("ply_" + (10 + (opIndex % 5)))
                                        .strikerId("ply_" + ((opIndex % 11) + 1))
                                        .nonStrikerId("ply_" + (((opIndex + 1) % 11) + 1))
                                        .runsOffBat(runs)
                                        .isBoundary(boundary)
                                        .boundaryType(bType)
                                        .coordinates(DeliveryCoordinatesDto.builder()
                                                .wagonWheelAngleDegrees((opIndex * 17.5) % 360)
                                                .wagonWheelZone("COVER")
                                                .wagonWheelDistanceMeters(65.0)
                                                .pitchMapX(1.2)
                                                .pitchMapY(7.8)
                                                .pitchLength("GOOD_LENGTH")
                                                .pitchLine("OFF_STUMP")
                                                .build())
                                        .ballSpeedKmph(130.0 + (opIndex % 15))
                                        .build();

                                var res = scoringService.recordDelivery(ctx.organizer, matchId, req);
                                assertNotNull(res.getDeliveryId());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                deliveryLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Record Wicket (API 157) & Retire Batsman (API 161) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    RecordWicketRequest req = RecordWicketRequest.builder()
                                            .inningsNumber(1)
                                            .overNumber((opIndex / 6) % 20)
                                            .ballNumberInOver((opIndex % 6) + 1)
                                            .bowlerId("ply_12")
                                            .strikerId("ply_1")
                                            .nonStrikerId("ply_2")
                                            .dismissal(DismissalDto.builder()
                                                    .type("CAUGHT")
                                                    .dismissedPlayerId("ply_1")
                                                    .dismissedRole("STRIKER")
                                                    .primaryFielderId("ply_14")
                                                    .build())
                                            .nextBatsmanId("ply_" + ((opIndex % 8) + 3))
                                            .build();
                                    var res = scoringService.recordWicket(ctx.organizer, matchId, req);
                                    assertNotNull(res.getDeliveryId());
                                } else {
                                    RetireBatsmanRequest req = RetireBatsmanRequest.builder()
                                            .playerId("ply_2")
                                            .retirementType("RETIRED_HURT")
                                            .incomingBatsmanId("ply_5")
                                            .build();
                                    var res = scoringService.retireBatsman(ctx.organizer, matchId, req);
                                    assertNotNull(res.getRetiredPlayerId());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                wicketLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Complete Over (API 160) & Commentary Note (API 162) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    CompleteOverRequest req = CompleteOverRequest.builder()
                                            .completedOverNumber((opIndex % 20))
                                            .nextBowlerPlayerId("ply_" + ((opIndex % 5) + 10))
                                            .build();
                                    var res = scoringService.completeOver(ctx.organizer, matchId, req);
                                    assertNotNull(res.getCompletedOver());
                                } else {
                                    AddCommentaryNoteRequest req = AddCommentaryNoteRequest.builder()
                                            .commentaryText("Spectacular shot! High into the stands for SIX! (Ball #" + opIndex + ")")
                                            .isMilestone(opIndex % 10 == 0)
                                            .build();
                                    scoringService.addCommentary(ctx.organizer, matchId, seededDeliveryIds.get(matchId), req);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                overNoteLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Undo Last Delivery (API 158) & Edit Historical Delivery (API 159) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    // Ensure delivery exists before undoing
                                    RecordDeliveryRequest quickReq = RecordDeliveryRequest.builder()
                                            .inningsNumber(1)
                                            .overNumber(1)
                                            .ballNumberInOver(1)
                                            .bowlerId("ply_12")
                                            .strikerId("ply_1")
                                            .nonStrikerId("ply_2")
                                            .runsOffBat(1)
                                            .build();
                                    scoringService.recordDelivery(ctx.organizer, matchId, quickReq);
                                    var res = scoringService.undoDelivery(ctx.organizer, matchId);
                                    assertNotNull(res.getRestoredScore());
                                } else {
                                    EditHistoricalDeliveryRequest req = EditHistoricalDeliveryRequest.builder()
                                            .correctedRunsOffBat(2)
                                            .correctedExtraType(null)
                                            .correctedExtraRuns(0)
                                            .build();
                                    scoringService.editDelivery(ctx.organizer, matchId, seededDeliveryIds.get(matchId), req);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                undoEditLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Live Match State Full Sync (API 165) - 1,000 Ops
                                UserPrincipal spectator = ctx.spectators.get(opIndex % ctx.spectators.size());
                                var res = scoringService.getLiveMatchState(spectator, matchId);
                                assertNotNull(res.getMatchId());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                liveSyncLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent scoring op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 scoring tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent scoring operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Scoring benchmark finished in {} ms", totalDurationMs);

            // 8. Performance Statistics & Assertions
            Collections.sort(latenciesMs);
            long minLatency = latenciesMs.isEmpty() ? 0 : latenciesMs.get(0);
            long maxLatency = latenciesMs.isEmpty() ? 0 : latenciesMs.get(latenciesMs.size() - 1);
            double avgLatency = latenciesMs.stream().mapToLong(Long::longValue).average().orElse(0.0);
            long p50 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.50));
            long p95 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.95));
            long p99 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.99));
            double throughput = (TOTAL_OPERATIONS * 1000.0) / totalDurationMs;

            log.info("================================================================================");
            log.info("MODULE 23 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 156 Deliveries)    Avg Latency: {} ms ({} ops)", avg(deliveryLatencies), deliveryLatencies.size());
            log.info("Group 1 (API 157/161 Wickets)   Avg Latency: {} ms ({} ops)", avg(wicketLatencies), wicketLatencies.size());
            log.info("Group 2 (API 160/162 Over/Note) Avg Latency: {} ms ({} ops)", avg(overNoteLatencies), overNoteLatencies.size());
            log.info("Group 3 (API 158/159 Undo/Edit) Avg Latency: {} ms ({} ops)", avg(undoEditLatencies), undoEditLatencies.size());
            log.info("Group 4 (API 165 Live Sync)     Avg Latency: {} ms ({} ops)", avg(liveSyncLatencies), liveSyncLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 9. Database Verification: Check persisted records in PostgreSQL
            Integer persistedDeliveries = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_deliveries", Integer.class
            );
            Integer persistedCoords = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM delivery_coordinates", Integer.class
            );
            Integer persistedPlayerStats = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_player_stats", Integer.class
            );
            Integer persistedPartnerships = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_partnerships", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Deliveries = {}", persistedDeliveries);
            log.info("POSTGRESQL AUDIT: Persisted Coordinates = {}", persistedCoords);
            log.info("POSTGRESQL AUDIT: Persisted Player Stats = {}", persistedPlayerStats);
            log.info("POSTGRESQL AUDIT: Persisted Partnerships = {}", persistedPartnerships);

            assertTrue(persistedDeliveries != null && persistedDeliveries >= 1000, "Deliveries must be persisted in DB");
            assertTrue(persistedCoords != null && persistedCoords >= 500, "Coordinates must be persisted in DB");
            assertTrue(persistedPlayerStats != null && persistedPlayerStats >= 4, "Player stats must be persisted in DB");
            assertTrue(persistedPartnerships != null && persistedPartnerships >= 2, "Partnerships must be persisted in DB");

            // Test API 163 (Conclude Innings) & API 164 (Finalize Match) synchronously
            ConcludeInningsRequest concReq = ConcludeInningsRequest.builder().reason("OVERS_COMPLETED").build();
            var concRes = scoringService.concludeInnings(ctx.organizer, ctx.matchPublicIds.get(0), 1, concReq);
            assertNotNull(concRes);
            assertEquals(1, concRes.getInningsNumber());
            log.info("API 163 Verification Passed: Innings 1 concluded with target {}", concRes.getTargetRuns());

            FinalizeMatchRequest finReq = FinalizeMatchRequest.builder()
                    .winnerTeamId(String.valueOf(ctx.teamIds.get(0)))
                    .winMargin("24 runs")
                    .playerOfTheMatchId("ply_101")
                    .build();
            var finRes = scoringService.finalizeMatch(ctx.organizer, ctx.matchPublicIds.get(0), finReq);
            assertNotNull(finRes);
            assertEquals("COMPLETED", finRes.getStatus());
            log.info("API 164 Verification Passed: Match {} completed, result: {}", finRes.getMatchId(), finRes.getResult());
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
