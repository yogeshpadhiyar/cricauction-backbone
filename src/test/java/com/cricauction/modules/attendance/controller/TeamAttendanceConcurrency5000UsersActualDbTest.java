package com.cricauction.modules.attendance.controller;

import com.cricauction.modules.attendance.dto.request.*;
import com.cricauction.modules.attendance.service.AttendanceService;
import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.match.dto.CreateMatchFixtureRequest;
import com.cricauction.modules.match.service.MatchService;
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
public class TeamAttendanceConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private AttendanceService attendanceService;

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
            List<UserPrincipal> squadPlayers,
            List<Long> teamIds,
            List<String> matchPublicIds
    ) {}

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 30 Team Attendance & RSVP on ACTUAL PostgreSQL DB")
    void execute5000AttendanceBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 30 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 206 (Poll), API 207 (RSVP), API 208 (Roster), API 209 (Remind), API 210 (Override), API 211 (Export)");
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
                        "AttendanceUser " + i,
                        "attendanceuser" + i + "@cricauction-test.internal",
                        "+9185" + String.format("%08d", i),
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
                .roles(List.of("ROLE_ORGANIZER", "ROLE_CAPTAIN"))
                .isVerified(true)
                .isActive(true)
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_ORGANIZER")))
                .build();

        // 3. Create host tournament
        long runId = System.currentTimeMillis();
        CreateTournamentRequest tourReq = CreateTournamentRequest.builder()
                .name("Pro Attendance Trophy " + runId)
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
            String tName = "Attendance Team " + i + " " + runId;
            Long teamId = jdbcTemplate.queryForObject(
                    "INSERT INTO teams (tournament_id, name, captain_name, captain_mobile, initial_budget, remaining_budget, status, captain_id, invite_code, version, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, 500000000, 500000000, 'Approved', ?, ?, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) RETURNING id",
                    Long.class,
                    numericTournamentId,
                    tName,
                    (String) captainUser.get("full_name"),
                    (String) captainUser.get("mobile"),
                    captainId,
                    "INV-AT-" + i + "-" + runId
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
        log.info("Initialized 2 Matches for Attendance testing: [{}] and [{}]", matchPublicIds.get(0), matchPublicIds.get(1));

        // 6. Build squad players
        List<UserPrincipal> squadPlayers = new ArrayList<>();
        for (int i = 0; i < 200 && i < userRows.size(); i++) {
            Map<String, Object> u = userRows.get(i);
            squadPlayers.add(UserPrincipal.builder()
                    .id(((Number) u.get("id")).longValue())
                    .fullName((String) u.get("full_name"))
                    .email((String) u.get("email"))
                    .mobile((String) u.get("mobile"))
                    .role(UserRole.PLAYER)
                    .roles(List.of("ROLE_PLAYER", "ROLE_CAPTAIN"))
                    .isVerified(true)
                    .isActive(true)
                    .authorities(List.of(new SimpleGrantedAuthority("ROLE_PLAYER")))
                    .build());
        }

        BenchmarkContext ctx = new BenchmarkContext(
                tournamentId,
                numericTournamentId,
                organizer,
                squadPlayers,
                teamIds,
                matchPublicIds
        );

        // Pre-create polls for both matches
        attendanceService.createPoll(organizer, String.valueOf(teamIds.get(0)), matchPublicIds.get(0),
                CreateAttendancePollRequest.builder()
                        .rsvpDeadline(Instant.now().plusSeconds(86400))
                        .matchCallTime("14:15")
                        .groundLocation("Lalbhai Contractor Stadium")
                        .notes("White jerseys required")
                        .build());

        attendanceService.createPoll(organizer, String.valueOf(teamIds.get(2)), matchPublicIds.get(1),
                CreateAttendancePollRequest.builder()
                        .rsvpDeadline(Instant.now().plusSeconds(86400))
                        .matchCallTime("13:30")
                        .groundLocation("Narendra Modi Stadium")
                        .notes("Be on time")
                        .build());

        // 7. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> pollLatencies = new CopyOnWriteArrayList<>();
        List<Long> rsvpLatencies = new CopyOnWriteArrayList<>();
        List<Long> rosterLatencies = new CopyOnWriteArrayList<>();
        List<Long> remindOverrideLatencies = new CopyOnWriteArrayList<>();
        List<Long> exportLatencies = new CopyOnWriteArrayList<>();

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
                        int mIdx = opIndex % ctx.matchPublicIds.size();
                        String matchId = ctx.matchPublicIds.get(mIdx);
                        Long teamId = (mIdx == 0) ? ctx.teamIds.get(0) : ctx.teamIds.get(2);
                        String teamIdStr = String.valueOf(teamId);
                        UserPrincipal user = ctx.squadPlayers.get(opIndex % ctx.squadPlayers.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Create Match Availability Poll (API 206) - 1,000 Ops
                                CreateAttendancePollRequest req = CreateAttendancePollRequest.builder()
                                        .rsvpDeadline(Instant.now().plusSeconds(86400))
                                        .matchCallTime("14:" + (15 + (opIndex % 30)))
                                        .groundLocation("Lalbhai Contractor Stadium")
                                        .notes("Team meeting before warmup")
                                        .build();
                                attendanceService.createPoll(ctx.organizer, teamIdStr, matchId, req);
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                pollLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Player RSVP Submission (API 207) - 1,000 Ops
                                String status = switch (opIndex % 3) {
                                    case 0 -> "AVAILABLE";
                                    case 1 -> "UNAVAILABLE";
                                    default -> "TENTATIVE";
                                };
                                PlayerRsvpRequest req = PlayerRsvpRequest.builder()
                                        .status(status)
                                        .note("Reaching by call time " + opIndex)
                                        .build();
                                attendanceService.recordRsvp(user, teamIdStr, matchId, req);
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                rsvpLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Get Team Match Attendance Roster (API 208) - 1,000 Ops
                                var res = attendanceService.getAttendanceRoster(user, teamIdStr, matchId);
                                assertNotNull(res.getSummary());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                rosterLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Push Ping Remind (API 209) & Override Availability (API 210) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = attendanceService.sendReminders(ctx.organizer, teamIdStr, matchId);
                                    assertNotNull(res);
                                } else {
                                    OverrideAvailabilityRequest req = OverrideAvailabilityRequest.builder()
                                            .status("AVAILABLE")
                                            .overrideReason("Confirmed on WhatsApp")
                                            .build();
                                    attendanceService.overrideAvailability(ctx.organizer, teamIdStr, matchId, "ply_101", req);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                remindOverrideLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Export Attendance Sheet (API 211) - 1,000 Ops
                                var res = attendanceService.exportAttendance(user, teamIdStr, matchId);
                                assertNotNull(res.getFormattedText());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                exportLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent attendance op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 attendance tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent attendance operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Attendance benchmark finished in {} ms", totalDurationMs);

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
            log.info("MODULE 30 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 206 Poll Creation)   Avg Latency: {} ms ({} ops)", avg(pollLatencies), pollLatencies.size());
            log.info("Group 1 (API 207 RSVP Submission) Avg Latency: {} ms ({} ops)", avg(rsvpLatencies), rsvpLatencies.size());
            log.info("Group 2 (API 208 Attendance Roster) Avg Latency: {} ms ({} ops)", avg(rosterLatencies), rosterLatencies.size());
            log.info("Group 3 (API 209/210 Remind/Override) Avg Latency: {} ms ({} ops)", avg(remindOverrideLatencies), remindOverrideLatencies.size());
            log.info("Group 4 (API 211 Export Sheet)    Avg Latency: {} ms ({} ops)", avg(exportLatencies), exportLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 9. Database Verification: Check persisted records in PostgreSQL
            Integer persistedPolls = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_attendance_polls", Integer.class
            );
            Integer persistedRsvps = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM match_attendance_rsvps", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Attendance Polls = {}", persistedPolls);
            log.info("POSTGRESQL AUDIT: Persisted Attendance RSVPs = {}", persistedRsvps);

            assertTrue(persistedPolls != null && persistedPolls >= 2, "Polls must be persisted");
            assertTrue(persistedRsvps != null && persistedRsvps >= 10, "RSVPs must be persisted");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
