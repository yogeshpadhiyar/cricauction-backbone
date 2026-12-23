package com.cricauction.modules.rainanddls.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.match.dto.CreateMatchFixtureRequest;
import com.cricauction.modules.match.service.MatchService;
import com.cricauction.modules.rainanddls.dto.request.*;
import com.cricauction.modules.rainanddls.dto.response.*;
import com.cricauction.modules.rainanddls.service.RainAndDlsService;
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
public class RainAndDlsConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private RainAndDlsService rainAndDlsService;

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
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 24 Rain Rules, DLS & Super Overs on ACTUAL PostgreSQL DB")
    void execute5000RainAndDlsBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 24 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 166 (Rain Interruption), API 167 (DLS Recalculate), API 168 (Par Score), API 169 (Super Over Start), API 170 (SO Delivery), API 171 (SO Finalize)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Mathematical DLS Engine + BoundedLruCache");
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
                        "DlsUser " + i,
                        "dlsuser" + i + "@cricauction-test.internal",
                        "+9191" + String.format("%08d", i),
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
                .name("Pro DLS Super Over Trophy " + runId)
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
            String tName = "DLS Team " + i + " " + runId;
            Long teamId = jdbcTemplate.queryForObject(
                    "INSERT INTO teams (tournament_id, name, captain_name, captain_mobile, initial_budget, remaining_budget, status, captain_id, invite_code, version, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, 500000000, 500000000, 'Approved', ?, ?, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) RETURNING id",
                    Long.class,
                    numericTournamentId,
                    tName,
                    (String) captainUser.get("full_name"),
                    (String) captainUser.get("mobile"),
                    captainId,
                    "INV-DLS-" + i + "-" + runId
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
        log.info("Initialized 2 Matches for DLS & Super Overs: [{}] and [{}]", matchPublicIds.get(0), matchPublicIds.get(1));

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

        // Pre-initiate Super Over per match so deliveries can be submitted seamlessly
        for (int m = 0; m < matchPublicIds.size(); m++) {
            String mId = matchPublicIds.get(m);
            Long t1 = (m == 0) ? teamIds.get(0) : teamIds.get(2);
            Long t2 = (m == 0) ? teamIds.get(1) : teamIds.get(3);
            InitiateSuperOverRequest initReq = InitiateSuperOverRequest.builder()
                    .battingFirstTeamId(String.valueOf(t1))
                    .bowlingFirstTeamId(String.valueOf(t2))
                    .strikerPlayerId("ply_101")
                    .nonStrikerPlayerId("ply_102")
                    .bowlerPlayerId("ply_201")
                    .build();
            rainAndDlsService.initiateSuperOver(organizer, mId, initReq);
        }

        // 7. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> interruptionLatencies = new CopyOnWriteArrayList<>();
        List<Long> dlsRecalcLatencies = new CopyOnWriteArrayList<>();
        List<Long> parScoreLatencies = new CopyOnWriteArrayList<>();
        List<Long> superOverDeliveryLatencies = new CopyOnWriteArrayList<>();
        List<Long> superOverFinalizeLatencies = new CopyOnWriteArrayList<>();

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
                        Long team1Id = (matchIdx == 0) ? ctx.teamIds.get(0) : ctx.teamIds.get(2);
                        Long team2Id = (matchIdx == 0) ? ctx.teamIds.get(1) : ctx.teamIds.get(3);

                        switch (group) {
                            case 0 -> {
                                // Group 0: Log Rain Delay Interruption (API 166) - 1,000 Ops
                                LogInterruptionRequest req = LogInterruptionRequest.builder()
                                        .reason("RAIN")
                                        .interruptedAtOver(12.0 + ((opIndex % 6) / 10.0))
                                        .inningsNumber((opIndex % 2) + 1)
                                        .build();
                                var res = rainAndDlsService.logInterruption(ctx.organizer, matchId, req);
                                assertNotNull(res.getInterruptedAt());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                interruptionLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Apply DLS Recalculation (API 167) - 1,000 Ops
                                ApplyDlsRecalculationRequest req = ApplyDlsRecalculationRequest.builder()
                                        .interruptedAtOver(12.2)
                                        .wicketsLostAtStoppage((opIndex % 5))
                                        .originalOvers(20)
                                        .revisedOvers(15)
                                        .team1TotalRuns(164)
                                        .build();
                                var res = rainAndDlsService.applyDlsRecalculation(ctx.organizer, matchId, req);
                                assertNotNull(res.getRevisedTargetRuns());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                dlsRecalcLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Get Live DLS Par Score Table (API 168) - 1,000 Ops
                                UserPrincipal spectator = ctx.spectators.get(opIndex % ctx.spectators.size());
                                var res = rainAndDlsService.getDlsParScore(spectator, matchId);
                                assertNotNull(res.getStatus());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                parScoreLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Super Over Delivery (API 170) & Super Over Initiation (API 169) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    RecordSuperOverDeliveryRequest req = RecordSuperOverDeliveryRequest.builder()
                                            .inningsNumber((opIndex % 2) + 1)
                                            .ballNumber((opIndex % 6) + 1)
                                            .bowlerId("ply_101")
                                            .strikerId("ply_202")
                                            .nonStrikerId("ply_203")
                                            .runsOffBat(opIndex % 5)
                                            .isWicket(opIndex % 12 == 0)
                                            .build();
                                    var res = rainAndDlsService.recordSuperOverDelivery(ctx.organizer, matchId, req);
                                    assertNotNull(res.getSuperOverScore());
                                } else {
                                    InitiateSuperOverRequest req = InitiateSuperOverRequest.builder()
                                            .battingFirstTeamId(String.valueOf(team1Id))
                                            .bowlingFirstTeamId(String.valueOf(team2Id))
                                            .build();
                                    var res = rainAndDlsService.initiateSuperOver(ctx.organizer, matchId, req);
                                    assertNotNull(res.getSuperOverId());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                superOverDeliveryLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Super Over Finalization (API 171) & Cached Par Score Reads (API 168) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = rainAndDlsService.finalizeSuperOver(ctx.organizer, matchId);
                                    assertNotNull(res.getResult());
                                } else {
                                    UserPrincipal spectator = ctx.spectators.get(opIndex % ctx.spectators.size());
                                    var res = rainAndDlsService.getDlsParScore(spectator, matchId);
                                    assertNotNull(res.getParScore());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                superOverFinalizeLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent DLS op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 DLS & Super Over tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent DLS operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Benchmark finished in {} ms", totalDurationMs);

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
            log.info("MODULE 24 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 166 Interruption)  Avg Latency: {} ms ({} ops)", avg(interruptionLatencies), interruptionLatencies.size());
            log.info("Group 1 (API 167 DLS Recalc)    Avg Latency: {} ms ({} ops)", avg(dlsRecalcLatencies), dlsRecalcLatencies.size());
            log.info("Group 2 (API 168 Par Score)     Avg Latency: {} ms ({} ops)", avg(parScoreLatencies), parScoreLatencies.size());
            log.info("Group 3 (API 169/170 SO Balls)  Avg Latency: {} ms ({} ops)", avg(superOverDeliveryLatencies), superOverDeliveryLatencies.size());
            log.info("Group 4 (API 171 SO Finalize)   Avg Latency: {} ms ({} ops)", avg(superOverFinalizeLatencies), superOverFinalizeLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 9. Database Verification: Check persisted records in PostgreSQL
            Integer persistedInterruptions = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_interruptions", Integer.class
            );
            Integer persistedDls = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_dls_state", Integer.class
            );
            Integer persistedSuperOvers = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM super_over_innings", Integer.class
            );
            Integer persistedSoDeliveries = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM super_over_deliveries", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Interruptions = {}", persistedInterruptions);
            log.info("POSTGRESQL AUDIT: Persisted DLS States = {}", persistedDls);
            log.info("POSTGRESQL AUDIT: Persisted Super Over Innings = {}", persistedSuperOvers);
            log.info("POSTGRESQL AUDIT: Persisted Super Over Deliveries = {}", persistedSoDeliveries);

            assertTrue(persistedInterruptions != null && persistedInterruptions >= 1000, "Interruptions must be persisted");
            assertTrue(persistedDls != null && persistedDls >= 2, "DLS states must be persisted");
            assertTrue(persistedSuperOvers != null && persistedSuperOvers >= 2, "Super Over innings must be persisted");
            assertTrue(persistedSoDeliveries != null && persistedSoDeliveries >= 500, "Super Over deliveries must be persisted");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
