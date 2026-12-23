package com.cricauction.modules.marketplace.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.marketplace.dto.request.CreateMarketplaceListingRequest;
import com.cricauction.modules.marketplace.dto.request.ReportMarketplaceListingRequest;
import com.cricauction.modules.marketplace.service.MarketplaceService;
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
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
@ActiveProfiles("postgres")
public class MarketplaceConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private MarketplaceService marketplaceService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 17 Cricket Gear Marketplace on ACTUAL PostgreSQL DB")
    void execute5000MarketplaceBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 17 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 119 (Create), API 120 (Photos), API 121 (Search), API 122 (Detail), API 123 (Mark Sold), API 124 (Delete), API 125 (Save), API 126 (Get Saved), API 127 (My Listings), API 128 (Report)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Atomic Wishlist Toggles + BoundedLruCache");
        log.info("================================================================================");

        // 1. Fetch user accounts from PostgreSQL
        List<Map<String, Object>> rawUserRows = jdbcTemplate.queryForList(
                "SELECT id, full_name, email, mobile FROM users ORDER BY id ASC LIMIT 2500"
        );
        assertTrue(rawUserRows.size() >= 100, "Need at least 100 users for marketplace benchmark");

        List<UserPrincipal> users = new ArrayList<>();
        for (int i = 0; i < 200 && i < rawUserRows.size(); i++) {
            Map<String, Object> u = rawUserRows.get(i);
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

        // 2. Pre-seed 10 marketplace listings
        long runId = System.currentTimeMillis();
        List<String> seededListingIds = new ArrayList<>();

        for (int i = 0; i < 10; i++) {
            UserPrincipal seller = users.get(i);
            String lId = "mkt_seed_" + runId + "_" + i;

            jdbcTemplate.update(
                    "INSERT INTO marketplace_listings (public_id, seller_id, category, title, description, brand, condition, price, is_negotiable, city, state, contact_preference, status, views_count, created_at, updated_at) " +
                    "VALUES (?, ?, 'BAT', 'SS Ton Master Bat " + i + "', 'English willow bat in pristine condition', 'SS', 'LIKE_NEW', 4500.00, true, 'Surat', 'Gujarat', 'IN_APP', 'ACTIVE', 10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                    "ON CONFLICT (public_id) DO NOTHING",
                    lId, seller.getId()
            );
            seededListingIds.add(lId);

            Long listingPk = jdbcTemplate.queryForObject("SELECT id FROM marketplace_listings WHERE public_id = ?", Long.class, lId);
            jdbcTemplate.update(
                    "INSERT INTO marketplace_photos (listing_id, photo_url, display_order, created_at) " +
                    "VALUES (?, 'https://cdn.cricauction.app/marketplace/seed_" + i + ".jpg', 1, CURRENT_TIMESTAMP)",
                    listingPk
            );
        }

        // 3. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> createLatencies = new CopyOnWriteArrayList<>();
        List<Long> searchDetailLatencies = new CopyOnWriteArrayList<>();
        List<Long> saveWishlistLatencies = new CopyOnWriteArrayList<>();
        List<Long> myListingSoldLatencies = new CopyOnWriteArrayList<>();
        List<Long> photoReportDeleteLatencies = new CopyOnWriteArrayList<>();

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
                        UserPrincipal user = users.get(opIndex % 50);
                        UserPrincipal seller = users.get(opIndex % 10);
                        String defaultListingId = seededListingIds.get(opIndex % seededListingIds.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Create Listing (API 119) - 1,000 Ops
                                CreateMarketplaceListingRequest req = CreateMarketplaceListingRequest.builder()
                                        .category((opIndex % 2 == 0) ? "BAT" : "GLOVES")
                                        .title("Cricket Gear Item " + opIndex)
                                        .description("Top notch quality gear from Surat.")
                                        .brand("SG")
                                        .condition("LIKE_NEW")
                                        .price(new BigDecimal("3500.00"))
                                        .isNegotiable(true)
                                        .city("Surat")
                                        .state("Gujarat")
                                        .contactPreference("IN_APP")
                                        .photos(List.of("https://cdn.cricauction.app/marketplace/initial_" + opIndex + ".jpg"))
                                        .build();
                                var res = marketplaceService.createListing(user, req);
                                assertNotNull(res.getListingId());
                                assertNotNull(res.getStatus());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                createLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Search Listings (API 121) & Detail (API 122) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var res = marketplaceService.searchListings("BAT", "Surat", "LIKE_NEW", null, null, 1, 20);
                                    assertNotNull(res.getItems());
                                } else {
                                    var res = marketplaceService.getListingDetail(defaultListingId);
                                    assertNotNull(res.getTitle());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                searchDetailLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Save / Wishlist (API 125) & Get Saved (API 126) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    UserPrincipal wishlister = users.get(100 + (opIndex % 50));
                                    var saveRes = marketplaceService.toggleSaveListing(wishlister, defaultListingId);
                                    assertNotNull(saveRes.getListingId());
                                } else {
                                    UserPrincipal wishlister = users.get(100 + (opIndex % 50));
                                    var listRes = marketplaceService.getSavedListings(wishlister);
                                    assertNotNull(listRes);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                saveWishlistLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: My Listings (API 127) & Mark Sold (API 123) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    var myRes = marketplaceService.getMyListings(seller, "ACTIVE", 1, 10);
                                    assertNotNull(myRes.getItems());
                                } else {
                                    // Seller marks their listing as sold
                                    var soldRes = marketplaceService.markAsSold(seller, defaultListingId);
                                    assertEquals("SOLD", soldRes.getStatus());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                myListingSoldLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Photos (API 120), Report (API 128) & Delete (API 124) - 1,000 Ops
                                int sub = opIndex % 3;
                                if (sub == 0) {
                                    List<String> urls = List.of("https://cdn.cricauction.app/marketplace/photo_add_" + opIndex + ".jpg");
                                    var photoRes = marketplaceService.uploadPhotos(seller, defaultListingId, urls);
                                    assertNotNull(photoRes.getUploadedUrls());
                                } else if (sub == 1) {
                                    ReportMarketplaceListingRequest repReq = ReportMarketplaceListingRequest.builder()
                                            .reason("SPAM_LISTING")
                                            .description("Duplicate test posting")
                                            .build();
                                    marketplaceService.reportListing(user, defaultListingId, repReq);
                                } else {
                                    // Create and delete ephemeral listing
                                    CreateMarketplaceListingRequest ephem = CreateMarketplaceListingRequest.builder()
                                            .category("BALL")
                                            .title("Ephemeral Ball " + opIndex)
                                            .description("Quick delete item")
                                            .condition("GOOD")
                                            .price(new BigDecimal("500.00"))
                                            .city("Surat")
                                            .build();
                                    var created = marketplaceService.createListing(user, ephem);
                                    marketplaceService.deleteListing(user, created.getListingId());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                photoReportDeleteLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent Marketplace op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 marketplace tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent marketplace operations...");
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
            log.info("BENCHMARK COMPLETED: 5,000 Concurrent Operations Module 17 Cricket Gear Marketplace");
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
            log.info("Create Listings (1k ops):    Avg = {} ms", String.format("%.2f", createLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Search & Detail (1k ops):    Avg = {} ms", String.format("%.2f", searchDetailLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Save / Wishlist (1k ops):    Avg = {} ms", String.format("%.2f", saveWishlistLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("My Listings / Sold (1k ops): Avg = {} ms", String.format("%.2f", myListingSoldLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Photos, Report, Del (1k ops):Avg = {} ms", String.format("%.2f", photoReportDeleteLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("================================================================================");
        }
    }
}
