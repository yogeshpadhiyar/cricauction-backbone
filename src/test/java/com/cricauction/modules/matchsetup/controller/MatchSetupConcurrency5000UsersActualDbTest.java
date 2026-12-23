package com.cricauction.modules.matchsetup.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.match.dto.CreateMatchFixtureRequest;
import com.cricauction.modules.match.service.MatchService;
import com.cricauction.modules.matchsetup.dto.PowerplayOverRuleDto;
import com.cricauction.modules.matchsetup.dto.request.*;
import com.cricauction.modules.matchsetup.dto.response.*;
import com.cricauction.modules.matchsetup.service.MatchSetupService;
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
public class MatchSetupConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private MatchSetupService matchSetupService;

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
            List<UserPrincipal> participants,
            List<Long> teamIds,
            List<String> matchPublicIds
    ) {}

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 22 Setup, Toss & Lineups on ACTUAL PostgreSQL DB")
    void execute5000MatchSetupBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 22 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 148 (Lineup), API 149 (Guest Player), API 150/151 (Toss), API 152/154 (Rules/Subs), API 155 (Pre-Match Summary)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Composite Idempotency + BoundedLruCache");
        log.info("================================================================================");

        // 1. Fetch or self-seed user accounts in PostgreSQL
        List<Map<String, Object>> rawUserRows = jdbcTemplate.queryForList(
                "SELECT id, full_name, email, mobile FROM users ORDER BY id ASC LIMIT 2500"
        );

        if (rawUserRows.size() < 100) {
            log.info("Seeding user accounts into PostgreSQL database for 5,000 benchmark...");
            List<Object[]> userBatch = new ArrayList<>();
            for (int i = rawUserRows.size() + 1; i <= 200; i++) {
                userBatch.add(new Object[]{
                        "SetupUser " + i,
                        "setupuser" + i + "@cricauction-test.internal",
                        "+9193" + String.format("%08d", i),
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

        // 3. Create Tournament
        long runId = System.currentTimeMillis();
        CreateTournamentRequest tourReq = CreateTournamentRequest.builder()
                .name("Pro Setup Trophy " + runId)
                .location("Surat")
                .ground("Lalbhai Contractor Stadium")
                .startDate(LocalDate.now().plusDays(2))
                .endDate(LocalDate.now().plusDays(15))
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

        // 4. Create 4 Teams in Tournament
        List<Long> teamIds = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            Map<String, Object> captainUser = userRows.get(i);
            Long captainId = ((Number) captainUser.get("id")).longValue();
            String tName = "Setup Team " + i + " " + runId;
            Long teamId = jdbcTemplate.queryForObject(
                    "INSERT INTO teams (tournament_id, name, captain_name, captain_mobile, initial_budget, remaining_budget, status, captain_id, invite_code, version, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, 500000000, 500000000, 'Approved', ?, ?, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) RETURNING id",
                    Long.class,
                    numericTournamentId,
                    tName,
                    (String) captainUser.get("full_name"),
                    (String) captainUser.get("mobile"),
                    captainId,
                    "INV-S-" + i + "-" + runId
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
        log.info("Initialized 2 Matches for testing: [{}] and [{}]", matchPublicIds.get(0), matchPublicIds.get(1));

        // 6. Build participants pool
        List<UserPrincipal> participants = new ArrayList<>();
        for (int i = 0; i < 200 && i < userRows.size(); i++) {
            Map<String, Object> u = userRows.get(i);
            participants.add(UserPrincipal.builder()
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
                participants,
                teamIds,
                matchPublicIds
        );

        // 7. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> lineupLatencies = new CopyOnWriteArrayList<>();
        List<Long> guestPlayerLatencies = new CopyOnWriteArrayList<>();
        List<Long> tossLatencies = new CopyOnWriteArrayList<>();
        List<Long> rulesAndSubsLatencies = new CopyOnWriteArrayList<>();
        List<Long> summaryLatencies = new CopyOnWriteArrayList<>();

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
                        Long teamId = (matchIdx == 0)
                                ? ctx.teamIds.get(opIndex % 2)
                                : ctx.teamIds.get(2 + (opIndex % 2));

                        switch (group) {
                            case 0 -> {
                                // Group 0: Submit Lineup (API 148) - 1,000 Ops
                                List<String> xi = List.of(
                                        "ply_" + ((opIndex % 11) + 1), "ply_" + ((opIndex % 11) + 2),
                                        "ply_3", "ply_4", "ply_5", "ply_6", "ply_7", "ply_8", "ply_9", "ply_10", "ply_11"
                                );
                                SubmitLineupRequest req = SubmitLineupRequest.builder()
                                        .captainPlayerId("ply_1")
                                        .viceCaptainPlayerId("ply_2")
                                        .wicketKeeperPlayerId("ply_3")
                                        .playingXiPlayerIds(xi)
                                        .substitutePlayerIds(List.of("ply_12", "ply_13", "ply_14", "ply_15"))
                                        .impactPlayerNominees(List.of("ply_12", "ply_13"))
                                        .build();
                                var res = matchSetupService.submitLineup(ctx.organizer, matchId, String.valueOf(teamId), req);
                                assertNotNull(res);
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                lineupLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Add Guest Player (API 149) - 1,000 Ops
                                AddGuestPlayerRequest req = AddGuestPlayerRequest.builder()
                                        .fullName("Guest Player " + opIndex)
                                        .mobile("+9198" + String.format("%08d", opIndex))
                                        .playingRole("All-Rounder")
                                        .battingStyle("Right-hand bat")
                                        .bowlingStyle("Right-arm medium")
                                        .build();
                                var res = matchSetupService.addGuestPlayer(ctx.organizer, matchId, String.valueOf(teamId), req);
                                assertNotNull(res.getGuestPlayerId());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                guestPlayerLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Coin Toss Flip & Decision (APIs 150 & 151) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    TriggerTossRequest req = TriggerTossRequest.builder()
                                            .callingTeamId(String.valueOf(teamId))
                                            .call((opIndex % 4 == 0) ? "HEADS" : "TAILS")
                                            .build();
                                    var res = matchSetupService.triggerToss(ctx.organizer, matchId, req);
                                    assertNotNull(res.getTossOutcome());
                                } else {
                                    RecordTossDecisionRequest req = RecordTossDecisionRequest.builder()
                                            .tossWinnerTeamId(String.valueOf(teamId))
                                            .electedTo((opIndex % 4 == 1) ? "BAT" : "BOWL")
                                            .pitchCondition("DRY")
                                            .weatherCondition("SUNNY")
                                            .groundCondition("HARD_OUTFIELD")
                                            .build();
                                    var res = matchSetupService.recordTossDecision(ctx.organizer, matchId, req);
                                    assertNotNull(res.getTossSummary());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                tossLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Configure Rules (API 152) & Substitutions (API 154) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    ConfigureMatchRulesRequest req = ConfigureMatchRulesRequest.builder()
                                            .totalOvers(20)
                                            .maxOversPerBowler(4)
                                            .ballType("LEATHER")
                                            .powerplayOvers(List.of(
                                                    PowerplayOverRuleDto.builder().type("MANDATORY").fromOver(1).toOver(6).build(),
                                                    PowerplayOverRuleDto.builder().type("BATTING").fromOver(11).toOver(12).build()
                                            ))
                                            .widePenaltyRuns(1)
                                            .noBallPenaltyRuns(1)
                                            .freeHitEnabled(true)
                                            .dlsApplicable(true)
                                            .build();
                                    var res = matchSetupService.configureMatchRules(ctx.organizer, matchId, req);
                                    assertNotNull(res.getTotalOvers());
                                } else {
                                    SubstitutePlayerRequest req = SubstitutePlayerRequest.builder()
                                            .teamId(String.valueOf(teamId))
                                            .outgoingPlayerId("ply_10")
                                            .incomingPlayerId("ply_12")
                                            .reason("IMPACT_PLAYER")
                                            .overNumber(8)
                                            .build();
                                    var res = matchSetupService.substitutePlayer(ctx.organizer, matchId, req);
                                    assertNotNull(res.getActivePlayerId());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                rulesAndSubsLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Pre-Match Summary Cached Read (API 155) - 1,000 Ops
                                UserPrincipal spectator = ctx.participants.get(opIndex % ctx.participants.size());
                                var res = matchSetupService.getPreMatchSummary(spectator, matchId);
                                assertNotNull(res.getMatchId());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                summaryLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 virtual tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent operations...");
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
            log.info("MODULE 22 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 148 Lineups)       Avg Latency: {} ms ({} ops)", avg(lineupLatencies), lineupLatencies.size());
            log.info("Group 1 (API 149 Guest Players) Avg Latency: {} ms ({} ops)", avg(guestPlayerLatencies), guestPlayerLatencies.size());
            log.info("Group 2 (API 150/151 Toss)      Avg Latency: {} ms ({} ops)", avg(tossLatencies), tossLatencies.size());
            log.info("Group 3 (API 152/154 Rules/Sub) Avg Latency: {} ms ({} ops)", avg(rulesAndSubsLatencies), rulesAndSubsLatencies.size());
            log.info("Group 4 (API 155 Summary Reads) Avg Latency: {} ms ({} ops)", avg(summaryLatencies), summaryLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 9. Database Verification: Check persisted records in PostgreSQL
            Integer persistedLineups = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_lineups", Integer.class
            );
            Integer persistedGuests = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_guest_players", Integer.class
            );
            Integer persistedToss = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_toss", Integer.class
            );
            Integer persistedRules = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_rules", Integer.class
            );
            Integer persistedSubs = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_substitutions", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Lineups = {}", persistedLineups);
            log.info("POSTGRESQL AUDIT: Persisted Guest Players = {}", persistedGuests);
            log.info("POSTGRESQL AUDIT: Persisted Toss Records = {}", persistedToss);
            log.info("POSTGRESQL AUDIT: Persisted Match Rules = {}", persistedRules);
            log.info("POSTGRESQL AUDIT: Persisted Substitutions = {}", persistedSubs);

            assertTrue(persistedLineups != null && persistedLineups >= 2, "Lineups must be persisted");
            assertTrue(persistedGuests != null && persistedGuests >= 500, "Guest players must be persisted");
            assertTrue(persistedToss != null && persistedToss >= 2, "Toss records must be persisted");
            assertTrue(persistedRules != null && persistedRules >= 2, "Match rules must be persisted");
            assertTrue(persistedSubs != null && persistedSubs >= 200, "Substitutions must be persisted");

            // Test API 153 (Start Innings) synchronously to verify full lifecycle
            StartInningsRequest inningsReq = StartInningsRequest.builder()
                    .inningsNumber(1)
                    .battingTeamId(String.valueOf(ctx.teamIds.get(0)))
                    .bowlingTeamId(String.valueOf(ctx.teamIds.get(1)))
                    .strikerPlayerId("ply_1")
                    .nonStrikerPlayerId("ply_2")
                    .openingBowlerPlayerId("ply_3")
                    .build();
            StartInningsResponse inningsRes = matchSetupService.startInnings(ctx.organizer, ctx.matchPublicIds.get(0), inningsReq);
            assertNotNull(inningsRes);
            assertEquals(1, inningsRes.getInningsNumber());
            assertNotNull(inningsRes.getStriker());
            assertNotNull(inningsRes.getBowler());
            log.info("API 153 Verification Passed: Innings 1 started for match {}", ctx.matchPublicIds.get(0));
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
