package com.cricauction.modules.whitelabel.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.match.dto.CreateMatchFixtureRequest;
import com.cricauction.modules.match.service.MatchService;
import com.cricauction.modules.tournament.dto.request.CreateTournamentRequest;
import com.cricauction.modules.tournament.dto.request.TournamentSettingsRequest;
import com.cricauction.modules.tournament.dto.response.CreateTournamentResponse;
import com.cricauction.modules.tournament.service.TournamentService;
import com.cricauction.modules.whitelabel.dto.request.ConfigureWhiteLabelRequest;
import com.cricauction.modules.whitelabel.dto.request.TriggerGraphicRequest;
import com.cricauction.modules.whitelabel.service.WhiteLabelService;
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
public class WhiteLabelConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private WhiteLabelService whiteLabelService;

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
            List<UserPrincipal> users,
            List<String> matchPublicIds
    ) {}

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 32 White-Label & Broadcast on ACTUAL PostgreSQL DB")
    void execute5000WhiteLabelBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 32 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 218 (Branding), API 219 (Overlay Config), API 220 (Embed Widget), API 221 (Trigger Graphic), API 222 (Match PDF), API 223 (Tournament Booklet)");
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
                        "WhiteLabelUser " + i,
                        "whitelabeluser" + i + "@cricauction-test.internal",
                        "+9183" + String.format("%08d", i),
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
                .roles(List.of("ROLE_ORGANIZER", "ROLE_SCORER"))
                .isVerified(true)
                .isActive(true)
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_ORGANIZER")))
                .build();

        // 3. Create host tournament
        long runId = System.currentTimeMillis();
        CreateTournamentRequest tourReq = CreateTournamentRequest.builder()
                .name("Pro WhiteLabel Premier League " + runId)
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

        // 4. Create 2 Teams
        List<Long> teamIds = new ArrayList<>();
        for (int i = 1; i <= 2; i++) {
            Map<String, Object> captainUser = userRows.get(i);
            Long captainId = ((Number) captainUser.get("id")).longValue();
            String tName = "Broadcast Team " + i + " " + runId;
            Long teamId = jdbcTemplate.queryForObject(
                    "INSERT INTO teams (tournament_id, name, captain_name, captain_mobile, initial_budget, remaining_budget, status, captain_id, invite_code, version, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, 500000000, 500000000, 'Approved', ?, ?, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) RETURNING id",
                    Long.class,
                    numericTournamentId,
                    tName,
                    (String) captainUser.get("full_name"),
                    (String) captainUser.get("mobile"),
                    captainId,
                    "INV-WL-" + i + "-" + runId
            );
            teamIds.add(teamId);
        }

        // 5. Create Match
        CreateMatchFixtureRequest matchReq = CreateMatchFixtureRequest.builder()
                .team1Id(teamIds.get(0))
                .team2Id(teamIds.get(1))
                .scheduledAt(Instant.now().plusSeconds(7200))
                .ground("Lalbhai Contractor Stadium")
                .overs(20)
                .build();
        var matchRes = matchService.createFixture(organizer, tournamentId, matchReq);
        List<String> matchPublicIds = List.of(matchRes.getId());

        // 6. Build test users
        List<UserPrincipal> users = new ArrayList<>();
        for (int i = 0; i < 200 && i < userRows.size(); i++) {
            Map<String, Object> u = userRows.get(i);
            users.add(UserPrincipal.builder()
                    .id(((Number) u.get("id")).longValue())
                    .fullName((String) u.get("full_name"))
                    .email((String) u.get("email"))
                    .mobile((String) u.get("mobile"))
                    .role(UserRole.PLAYER)
                    .roles(List.of("ROLE_PLAYER", "ROLE_SCORER"))
                    .isVerified(true)
                    .isActive(true)
                    .authorities(List.of(new SimpleGrantedAuthority("ROLE_PLAYER")))
                    .build());
        }

        BenchmarkContext ctx = new BenchmarkContext(
                tournamentId,
                numericTournamentId,
                organizer,
                users,
                matchPublicIds
        );

        // Pre-configure initial branding
        whiteLabelService.configureWhiteLabel(organizer, tournamentId,
                ConfigureWhiteLabelRequest.builder()
                        .appName("Surat Premier League Official")
                        .primaryColorHex("#1E3A8A")
                        .accentColorHex("#F59E0B")
                        .customDomain("spl-" + runId + ".cricauction.app")
                        .exclusiveSponsorOnly(true)
                        .build());

        // 7. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> brandingLatencies = new CopyOnWriteArrayList<>();
        List<Long> overlayLatencies = new CopyOnWriteArrayList<>();
        List<Long> widgetLatencies = new CopyOnWriteArrayList<>();
        List<Long> triggerLatencies = new CopyOnWriteArrayList<>();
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
                        String matchId = ctx.matchPublicIds.get(0);
                        UserPrincipal user = ctx.users.get(opIndex % ctx.users.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Configure White-Label Branding (API 218) - 1,000 Ops
                                ConfigureWhiteLabelRequest req = ConfigureWhiteLabelRequest.builder()
                                        .appName("Surat League " + (opIndex % 10))
                                        .primaryColorHex("#1E3A8A")
                                        .accentColorHex("#F59E0B")
                                        .customDomain("spl.cricauction.app")
                                        .exclusiveSponsorOnly(true)
                                        .build();
                                var res = whiteLabelService.configureWhiteLabel(ctx.organizer, ctx.tournamentId, req);
                                assertNotNull(res.getPortalUrl());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                brandingLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Get Broadcast Overlay Config (API 219) - 1,000 Ops
                                var res = whiteLabelService.getOverlayConfig(user, matchId);
                                assertNotNull(res.getBrowserSourceUrls());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                overlayLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Get Embeddable Widget Code (API 220) - 1,000 Ops
                                var res = whiteLabelService.getEmbedWidget(user, ctx.tournamentId, "dark", "100%");
                                assertNotNull(res.getIframeHtml());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                widgetLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Trigger Live Broadcast Graphic (API 221) - 1,000 Ops
                                String gType = switch (opIndex % 3) {
                                    case 0 -> "SIX_CELEBRATION";
                                    case 1 -> "FOUR_CELEBRATION";
                                    default -> "WICKET_ALERT";
                                };
                                TriggerGraphicRequest req = TriggerGraphicRequest.builder()
                                        .graphicType(gType)
                                        .sponsorLogoUrl("https://cdn.cricauction.app/sponsors/logo.png")
                                        .durationSeconds(5)
                                        .build();
                                whiteLabelService.triggerBroadcastGraphic(ctx.organizer, matchId, req);
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                triggerLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Match PDF & Tournament Booklet Exports (APIs 222 & 223) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = whiteLabelService.exportMatchPdf(user, matchId);
                                    assertNotNull(res.getPdfDownloadUrl());
                                } else {
                                    var res = whiteLabelService.exportTournamentBookletPdf(ctx.organizer, ctx.tournamentId);
                                    assertNotNull(res.getBookletPdfUrl());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                exportLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent white-label op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 white-label tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent white-label operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("White-label benchmark finished in {} ms", totalDurationMs);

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
            log.info("MODULE 32 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 218 WhiteLabel Brand) Avg Latency: {} ms ({} ops)", avg(brandingLatencies), brandingLatencies.size());
            log.info("Group 1 (API 219 Overlay Config)   Avg Latency: {} ms ({} ops)", avg(overlayLatencies), overlayLatencies.size());
            log.info("Group 2 (API 220 Embed Widget)     Avg Latency: {} ms ({} ops)", avg(widgetLatencies), widgetLatencies.size());
            log.info("Group 3 (API 221 Graphic Trigger)  Avg Latency: {} ms ({} ops)", avg(triggerLatencies), triggerLatencies.size());
            log.info("Group 4 (API 222/223 PDF Exports)  Avg Latency: {} ms ({} ops)", avg(exportLatencies), exportLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 9. Database Verification: Check persisted records in PostgreSQL
            Integer persistedConfigs = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM white_label_configs", Integer.class
            );
            Integer persistedTokens = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM broadcast_overlay_tokens", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted White-Label Configs = {}", persistedConfigs);
            log.info("POSTGRESQL AUDIT: Persisted Broadcast Tokens = {}", persistedTokens);

            assertTrue(persistedConfigs != null && persistedConfigs >= 1, "Configs must be persisted");
            assertTrue(persistedTokens != null && persistedTokens >= 1, "Tokens must be persisted");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
