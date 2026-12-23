package com.cricauction.modules.officials.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.match.dto.CreateMatchFixtureRequest;
import com.cricauction.modules.match.service.MatchService;
import com.cricauction.modules.officials.dto.FairPlayScoreDto;
import com.cricauction.modules.officials.dto.request.*;
import com.cricauction.modules.officials.service.OfficialsService;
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
public class MatchOfficialsConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private OfficialsService officialsService;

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
            List<UserPrincipal> officialsPool,
            List<Long> teamIds,
            List<String> matchPublicIds
    ) {}

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 26 Match Officials Management on ACTUAL PostgreSQL DB")
    void execute5000OfficialsBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 26 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 180 (Assign), API 181 (Check-In), API 182 (Report), API 183 (Assignments), API 184 (Certify), API 185 (Directory), API 186 (Rating)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Composite Role Idempotency + BoundedLruCache");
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
                        "OfficialUser " + i,
                        "officialuser" + i + "@cricauction-test.internal",
                        "+9189" + String.format("%08d", i),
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
                .name("Pro Officials Trophy " + runId)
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
            String tName = "Officials Team " + i + " " + runId;
            Long teamId = jdbcTemplate.queryForObject(
                    "INSERT INTO teams (tournament_id, name, captain_name, captain_mobile, initial_budget, remaining_budget, status, captain_id, invite_code, version, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, 500000000, 500000000, 'Approved', ?, ?, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) RETURNING id",
                    Long.class,
                    numericTournamentId,
                    tName,
                    (String) captainUser.get("full_name"),
                    (String) captainUser.get("mobile"),
                    captainId,
                    "INV-OF-" + i + "-" + runId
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
        log.info("Initialized 2 Matches for Officials testing: [{}] and [{}]", matchPublicIds.get(0), matchPublicIds.get(1));

        // 6. Build officials pool
        List<UserPrincipal> officialsPool = new ArrayList<>();
        for (int i = 0; i < 200 && i < userRows.size(); i++) {
            Map<String, Object> u = userRows.get(i);
            officialsPool.add(UserPrincipal.builder()
                    .id(((Number) u.get("id")).longValue())
                    .fullName((String) u.get("full_name"))
                    .email((String) u.get("email"))
                    .mobile((String) u.get("mobile"))
                    .role(UserRole.ORGANIZER)
                    .roles(List.of("ROLE_ORGANIZER", "ROLE_SCORER", "ROLE_CAPTAIN"))
                    .isVerified(true)
                    .isActive(true)
                    .authorities(List.of(new SimpleGrantedAuthority("ROLE_ORGANIZER")))
                    .build());
        }

        BenchmarkContext ctx = new BenchmarkContext(
                tournamentId,
                numericTournamentId,
                organizer,
                officialsPool,
                teamIds,
                matchPublicIds
        );

        // Pre-register certification for directory search
        for (int i = 0; i < 5; i++) {
            UserPrincipal p = ctx.officialsPool.get(i);
            officialsService.registerCertification(p, RegisterCertificationRequest.builder()
                    .officialType(i % 2 == 0 ? "UMPIRE" : "SCORER")
                    .associationName("Gujarat Cricket Association")
                    .certificationLevel("LEVEL_1")
                    .licenseNumber("LIC_CERT_" + i + "_" + runId)
                    .city("Surat")
                    .build());
        }

        // 7. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> assignLatencies = new CopyOnWriteArrayList<>();
        List<Long> checkInLatencies = new CopyOnWriteArrayList<>();
        List<Long> reportLatencies = new CopyOnWriteArrayList<>();
        List<Long> certRatingLatencies = new CopyOnWriteArrayList<>();
        List<Long> directoryLatencies = new CopyOnWriteArrayList<>();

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
                        UserPrincipal user = ctx.officialsPool.get(opIndex % ctx.officialsPool.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Assign Officials to Fixture (API 180) - 1,000 Ops
                                AssignOfficialsRequest req = AssignOfficialsRequest.builder()
                                        .mainUmpireUserId(String.valueOf(ctx.officialsPool.get(0).getId()))
                                        .legUmpireUserId(String.valueOf(ctx.officialsPool.get(1).getId()))
                                        .thirdUmpireUserId(String.valueOf(ctx.officialsPool.get(2).getId()))
                                        .officialScorerUserId(String.valueOf(ctx.officialsPool.get(3).getId()))
                                        .build();
                                officialsService.assignOfficials(ctx.organizer, matchId, req);
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                assignLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Ground Check-In (API 181) - 1,000 Ops
                                String role = switch (opIndex % 4) {
                                    case 0 -> "MAIN_UMPIRE";
                                    case 1 -> "LEG_UMPIRE";
                                    case 2 -> "THIRD_UMPIRE";
                                    default -> "OFFICIAL_SCORER";
                                };
                                OfficialCheckInRequest req = OfficialCheckInRequest.builder()
                                        .role(role)
                                        .latitude(21.158 + ((opIndex % 100) * 0.0001))
                                        .longitude(72.82 + ((opIndex % 100) * 0.0001))
                                        .build();
                                officialsService.checkIn(user, matchId, req);
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                checkInLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Submit Fair Play & Match Report (API 182) - 1,000 Ops
                                SubmitMatchReportRequest req = SubmitMatchReportRequest.builder()
                                        .pitchRating("GOOD")
                                        .outfieldRating("EXCELLENT")
                                        .fairPlayScores(List.of(
                                                FairPlayScoreDto.builder().teamId(String.valueOf(ctx.teamIds.get(0))).score(9.5).comments("Exemplary").build(),
                                                FairPlayScoreDto.builder().teamId(String.valueOf(ctx.teamIds.get(1))).score(8.5).comments("Disciplined").build()
                                        ))
                                        .disciplinaryIncidents(List.of())
                                        .build();
                                officialsService.submitReport(ctx.organizer, matchId, req);
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                reportLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Certification (API 184) & Captain Rating (API 186) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    RegisterCertificationRequest req = RegisterCertificationRequest.builder()
                                            .officialType(opIndex % 4 == 0 ? "UMPIRE" : "SCORER")
                                            .associationName("Gujarat Cricket Association")
                                            .certificationLevel("LEVEL_1")
                                            .licenseNumber("LIC_" + user.getId() + "_" + (opIndex % 2 == 0 ? "U" : "S"))
                                            .city("Surat")
                                            .build();
                                    officialsService.registerCertification(user, req);
                                } else {
                                    RateOfficialRequest req = RateOfficialRequest.builder()
                                            .rating((opIndex % 3) + 3)
                                            .feedback("Clear communication and fair judgments.")
                                            .build();
                                    officialsService.rateOfficial(user, matchId, String.valueOf(ctx.officialsPool.get(0).getId()), req);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                certRatingLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: My Assignments (API 183) & Search Directory (API 185) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = officialsService.getMyAssignments(user, "UPCOMING");
                                    assertNotNull(res);
                                } else {
                                    var res = officialsService.searchOfficials(user, "surat", "UMPIRE", 1, 20);
                                    assertNotNull(res.getItems());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                directoryLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent officials op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 officials tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent officials operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Officials benchmark finished in {} ms", totalDurationMs);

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
            log.info("MODULE 26 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 180 Assignments)    Avg Latency: {} ms ({} ops)", avg(assignLatencies), assignLatencies.size());
            log.info("Group 1 (API 181 Ground CheckIn) Avg Latency: {} ms ({} ops)", avg(checkInLatencies), checkInLatencies.size());
            log.info("Group 2 (API 182 Reports)        Avg Latency: {} ms ({} ops)", avg(reportLatencies), reportLatencies.size());
            log.info("Group 3 (API 184/186 Cert/Rate)  Avg Latency: {} ms ({} ops)", avg(certRatingLatencies), certRatingLatencies.size());
            log.info("Group 4 (API 183/185 Directory)  Avg Latency: {} ms ({} ops)", avg(directoryLatencies), directoryLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 9. Database Verification: Check persisted records in PostgreSQL
            Integer persistedOfficials = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_officials", Integer.class
            );
            Integer persistedCerts = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM official_certifications", Integer.class
            );
            Integer persistedReports = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_reports", Integer.class
            );
            Integer persistedRatings = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM official_ratings", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Match Officials = {}", persistedOfficials);
            log.info("POSTGRESQL AUDIT: Persisted Certifications = {}", persistedCerts);
            log.info("POSTGRESQL AUDIT: Persisted Match Reports = {}", persistedReports);
            log.info("POSTGRESQL AUDIT: Persisted Official Ratings = {}", persistedRatings);

            assertTrue(persistedOfficials != null && persistedOfficials >= 8, "Officials must be persisted in DB");
            assertTrue(persistedCerts != null && persistedCerts >= 5, "Certifications must be persisted in DB");
            assertTrue(persistedReports != null && persistedReports >= 2, "Reports must be persisted in DB");
            assertTrue(persistedRatings != null && persistedRatings >= 2, "Ratings must be persisted in DB");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
