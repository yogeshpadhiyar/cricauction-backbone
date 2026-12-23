package com.cricauction.modules.tournamentformat.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.tournament.dto.request.CreateTournamentRequest;
import com.cricauction.modules.tournament.dto.request.TournamentSettingsRequest;
import com.cricauction.modules.tournament.dto.response.CreateTournamentResponse;
import com.cricauction.modules.tournament.service.TournamentService;
import com.cricauction.modules.tournamentformat.dto.request.*;
import com.cricauction.modules.tournamentformat.service.TournamentFormatService;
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
public class TournamentFormatConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private TournamentFormatService formatService;

    @Autowired
    private TournamentService tournamentService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    record BenchmarkContext(
            String tournamentId,
            Long tournamentNumericId,
            UserPrincipal organizer,
            List<UserPrincipal> spectators,
            List<Long> teamIds
    ) {}

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 27 Multi-Stage Format & NRR on ACTUAL PostgreSQL DB")
    void execute5000FormatBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 27 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 187 (Structure), API 188 (Fixtures Auto-Gen), API 189 (Standings/NRR), API 190 (NRR Predictor), API 191 (Playoff Bracket), API 192 (Advance), API 193 (Tie-Breaker), API 194 (Recalculate)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Native Upsert + BoundedLruCache");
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
                        "FormatUser " + i,
                        "formatuser" + i + "@cricauction-test.internal",
                        "+9188" + String.format("%08d", i),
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
                .name("Pro MultiStage NRR Trophy " + runId)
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
            String tName = "Format Team " + i + " " + runId;
            Long teamId = jdbcTemplate.queryForObject(
                    "INSERT INTO teams (tournament_id, name, captain_name, captain_mobile, initial_budget, remaining_budget, status, captain_id, invite_code, version, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, 500000000, 500000000, 'Approved', ?, ?, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) RETURNING id",
                    Long.class,
                    numericTournamentId,
                    tName,
                    (String) captainUser.get("full_name"),
                    (String) captainUser.get("mobile"),
                    captainId,
                    "INV-FM-" + i + "-" + runId
            );
            teamIds.add(teamId);
        }

        // 5. Pre-configure initial structure
        ConfigureStructureRequest initStructReq = ConfigureStructureRequest.builder()
                .format("GROUPS_AND_IPL_PLAYOFFS")
                .groups(List.of(
                        ConfigureStructureRequest.GroupDefinition.builder()
                                .name("Pool A")
                                .teamIds(List.of(teamIds.get(0), teamIds.get(1)))
                                .build(),
                        ConfigureStructureRequest.GroupDefinition.builder()
                                .name("Pool B")
                                .teamIds(List.of(teamIds.get(2), teamIds.get(3)))
                                .build()
                ))
                .progression(Map.of("teamsPerGroupAdvancing", 2, "playoffStructure", "IPL_STYLE"))
                .build();
        formatService.configureStructure(organizer, tournamentId, initStructReq);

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
                teamIds
        );

        // 7. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> structFixtureLatencies = new CopyOnWriteArrayList<>();
        List<Long> standingsLatencies = new CopyOnWriteArrayList<>();
        List<Long> predictorLatencies = new CopyOnWriteArrayList<>();
        List<Long> playoffLatencies = new CopyOnWriteArrayList<>();
        List<Long> tieBreakRecalcLatencies = new CopyOnWriteArrayList<>();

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
                        UserPrincipal user = ctx.spectators.get(opIndex % ctx.spectators.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Configure Structure (API 187) & Fixture Generator (API 188) - 1,000 Ops
                                if (opIndex % 10 == 0) {
                                    AutoGenerateFixturesRequest req = AutoGenerateFixturesRequest.builder()
                                            .startDate(LocalDate.now().plusDays(2))
                                            .matchesPerDay(2)
                                            .matchTimings(List.of("09:00", "14:00"))
                                            .grounds(List.of("Lalbhai Contractor Stadium"))
                                            .build();
                                    var res = formatService.autoGenerateFixtures(ctx.organizer, ctx.tournamentId, req);
                                    assertNotNull(res);
                                } else {
                                    ConfigureStructureRequest req = ConfigureStructureRequest.builder()
                                            .format("GROUPS_AND_IPL_PLAYOFFS")
                                            .groups(List.of(
                                                    ConfigureStructureRequest.GroupDefinition.builder()
                                                            .name("Pool A")
                                                            .teamIds(List.of(ctx.teamIds.get(0), ctx.teamIds.get(1)))
                                                            .build(),
                                                    ConfigureStructureRequest.GroupDefinition.builder()
                                                            .name("Pool B")
                                                            .teamIds(List.of(ctx.teamIds.get(2), ctx.teamIds.get(3)))
                                                            .build()
                                            ))
                                            .build();
                                    formatService.configureStructure(ctx.organizer, ctx.tournamentId, req);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                structFixtureLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Group Standings & NRR Breakdown (API 189) - 1,000 Ops
                                String poolName = (opIndex % 2 == 0) ? "Pool A" : "Pool B";
                                var res = formatService.getGroupStandings(user, ctx.tournamentId, poolName);
                                assertNotNull(res.getTeams());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                standingsLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: NRR Scenario Predictor (API 190) - 1,000 Ops
                                NrrPredictorRequest req = NrrPredictorRequest.builder()
                                        .targetTeamId(ctx.teamIds.get(opIndex % ctx.teamIds.size()))
                                        .battingFirst(true)
                                        .projectedScore(160 + (opIndex % 20))
                                        .build();
                                var res = formatService.predictNrrScenario(user, ctx.tournamentId, req);
                                assertNotNull(res.getScenario());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                predictorLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Playoff Bracket (API 191) & Advance Playoff (API 192) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = formatService.getPlayoffBracket(user, ctx.tournamentId);
                                    assertNotNull(res.getQualifier1());
                                } else {
                                    AdvancePlayoffRequest req = AdvancePlayoffRequest.builder()
                                            .completedMatchId("match_q1")
                                            .winnerTeamId(ctx.teamIds.get(0))
                                            .build();
                                    formatService.advancePlayoff(ctx.organizer, ctx.tournamentId, req);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                playoffLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Tie-Breaker Rules (API 193) & Recalculate Standings (API 194) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    TieBreakerRulesRequest req = TieBreakerRulesRequest.builder()
                                            .priorityOrder(List.of("POINTS", "MOST_WINS", "NET_RUN_RATE", "HEAD_TO_HEAD"))
                                            .build();
                                    formatService.configureTieBreakerRules(ctx.organizer, ctx.tournamentId, req);
                                } else {
                                    formatService.recalculateStandings(ctx.organizer, ctx.tournamentId);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                tieBreakRecalcLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent tournament format op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 tournament format tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent tournament format operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Tournament format benchmark finished in {} ms", totalDurationMs);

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
            log.info("MODULE 27 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 187/188 Structure)   Avg Latency: {} ms ({} ops)", avg(structFixtureLatencies), structFixtureLatencies.size());
            log.info("Group 1 (API 189 Standings/NRR)   Avg Latency: {} ms ({} ops)", avg(standingsLatencies), standingsLatencies.size());
            log.info("Group 2 (API 190 Predictor)       Avg Latency: {} ms ({} ops)", avg(predictorLatencies), predictorLatencies.size());
            log.info("Group 3 (API 191/192 Playoff)     Avg Latency: {} ms ({} ops)", avg(playoffLatencies), playoffLatencies.size());
            log.info("Group 4 (API 193/194 Tie/Recalc)  Avg Latency: {} ms ({} ops)", avg(tieBreakRecalcLatencies), tieBreakRecalcLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 9. Database Verification: Check persisted records in PostgreSQL
            Integer persistedStages = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM tournament_stages", Integer.class
            );
            Integer persistedGroups = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM tournament_groups", Integer.class
            );
            Integer persistedStandings = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM tournament_group_standings", Integer.class
            );
            Integer persistedPlayoffs = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM tournament_playoffs", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Tournament Stages = {}", persistedStages);
            log.info("POSTGRESQL AUDIT: Persisted Tournament Groups = {}", persistedGroups);
            log.info("POSTGRESQL AUDIT: Persisted Group Standings = {}", persistedStandings);
            log.info("POSTGRESQL AUDIT: Persisted Playoff Slots = {}", persistedPlayoffs);

            assertTrue(persistedStages != null && persistedStages >= 1, "Stages must be persisted");
            assertTrue(persistedGroups != null && persistedGroups >= 2, "Groups must be persisted");
            assertTrue(persistedStandings != null && persistedStandings >= 4, "Standings must be persisted");
            assertTrue(persistedPlayoffs != null && persistedPlayoffs >= 4, "Playoffs must be persisted");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
