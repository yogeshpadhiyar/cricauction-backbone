package com.cricauction.modules.subscription.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.subscription.dto.request.CreateOrderRequest;
import com.cricauction.modules.subscription.dto.request.VerifyPaymentRequest;
import com.cricauction.modules.subscription.service.SubscriptionService;
import com.cricauction.security.UserPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
@ActiveProfiles("postgres")
public class SubscriptionConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private SubscriptionService subscriptionService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 31 Subscription & Monetization on ACTUAL PostgreSQL DB")
    void execute5000SubscriptionBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 31 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 212 (Plans), API 213 (Create Order), API 214 (Verify & Activate), API 215 (My Status), API 216 (Cancel), API 217 (Webhook)");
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
                        "SubUser " + i,
                        "subuser" + i + "@cricauction-test.internal",
                        "+9184" + String.format("%08d", i),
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

        // 2. Build test user principals
        List<UserPrincipal> users = new ArrayList<>();
        for (int i = 0; i < 200 && i < userRows.size(); i++) {
            Map<String, Object> u = userRows.get(i);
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

        // 3. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> plansLatencies = new CopyOnWriteArrayList<>();
        List<Long> orderLatencies = new CopyOnWriteArrayList<>();
        List<Long> verifyLatencies = new CopyOnWriteArrayList<>();
        List<Long> statusLatencies = new CopyOnWriteArrayList<>();
        List<Long> cancelWebhookLatencies = new CopyOnWriteArrayList<>();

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
                        UserPrincipal user = users.get(opIndex % users.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: List Available Pro Plans (API 212) - 1,000 Ops
                                var res = subscriptionService.listPlans();
                                assertNotNull(res);
                                assertFalse(res.isEmpty());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                plansLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Create Subscription Order (API 213) - 1,000 Ops
                                CreateOrderRequest req = CreateOrderRequest.builder()
                                        .planId(opIndex % 2 == 0 ? "plan_pro_annual" : "plan_pro_monthly")
                                        .gateway("RAZORPAY")
                                        .build();
                                var res = subscriptionService.createOrder(user, req);
                                assertNotNull(res.getOrderId());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                orderLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Verify Payment & Activate Pro (API 214) - 1,000 Ops
                                String orderId = "order_rzp_" + user.getId() + "_" + opIndex;
                                VerifyPaymentRequest req = VerifyPaymentRequest.builder()
                                        .orderId(orderId)
                                        .paymentId("pay_" + UUID.randomUUID().toString().substring(0, 8))
                                        .signature("sig_" + UUID.randomUUID().toString().substring(0, 16))
                                        .build();
                                var res = subscriptionService.verifyPayment(user, req);
                                assertTrue(res.getIsPro());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                verifyLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Get Current User Pro Membership Status (API 215) - 1,000 Ops
                                var res = subscriptionService.getMyStatus(user);
                                assertNotNull(res.getValidUntil());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                statusLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Cancel Renewal (API 216) & Gateway Webhook (API 217) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    subscriptionService.cancelRenewal(user);
                                } else {
                                    var res = subscriptionService.processWebhook("RAZORPAY", Map.of("event", "payment.captured"));
                                    assertNotNull(res);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                cancelWebhookLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent subscription op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 subscription tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent subscription operations...");
            benchmarkStartTime = System.currentTimeMillis();
            startGun.countDown();

            boolean completed = finishLatch.await(180, TimeUnit.SECONDS);
            long totalDurationMs = System.currentTimeMillis() - benchmarkStartTime;

            assertTrue(completed, "All 5,000 operations should complete within timeout");
            log.info("Subscription benchmark finished in {} ms", totalDurationMs);

            // 4. Performance Statistics & Assertions
            Collections.sort(latenciesMs);
            long minLatency = latenciesMs.isEmpty() ? 0 : latenciesMs.get(0);
            long maxLatency = latenciesMs.isEmpty() ? 0 : latenciesMs.get(latenciesMs.size() - 1);
            double avgLatency = latenciesMs.stream().mapToLong(Long::longValue).average().orElse(0.0);
            long p50 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.50));
            long p95 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.95));
            long p99 = latenciesMs.isEmpty() ? 0 : latenciesMs.get((int) (latenciesMs.size() * 0.99));
            double throughput = (TOTAL_OPERATIONS * 1000.0) / totalDurationMs;

            log.info("================================================================================");
            log.info("MODULE 31 BENCHMARK RESULTS: 5,000 CONCURRENT OPERATIONS (ACTUAL POSTGRESQL DB)");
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
            log.info("Group 0 (API 212 Plans Catalog)   Avg Latency: {} ms ({} ops)", avg(plansLatencies), plansLatencies.size());
            log.info("Group 1 (API 213 Create Orders)   Avg Latency: {} ms ({} ops)", avg(orderLatencies), orderLatencies.size());
            log.info("Group 2 (API 214 Verify/Activate) Avg Latency: {} ms ({} ops)", avg(verifyLatencies), verifyLatencies.size());
            log.info("Group 3 (API 215 Status Inquiry)  Avg Latency: {} ms ({} ops)", avg(statusLatencies), statusLatencies.size());
            log.info("Group 4 (API 216/217 Cancel/Hook) Avg Latency: {} ms ({} ops)", avg(cancelWebhookLatencies), cancelWebhookLatencies.size());
            log.info("================================================================================");

            assertEquals(TOTAL_OPERATIONS, successCount.get(), "All 5,000 operations must succeed");
            assertEquals(0, failureCount.get(), "No operations should fail");

            // 5. Database Verification: Check persisted records in PostgreSQL
            Integer persistedPlans = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM subscription_plans", Integer.class
            );
            Integer persistedOrders = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM subscription_payment_orders", Integer.class
            );
            Integer persistedSubscriptions = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM user_subscriptions", Integer.class
            );

            log.info("POSTGRESQL AUDIT: Persisted Subscription Plans = {}", persistedPlans);
            log.info("POSTGRESQL AUDIT: Persisted Payment Orders = {}", persistedOrders);
            log.info("POSTGRESQL AUDIT: Persisted Active Subscriptions = {}", persistedSubscriptions);

            assertTrue(persistedPlans != null && persistedPlans >= 2, "Plans must be persisted");
            assertTrue(persistedOrders != null && persistedOrders >= 1000, "Orders must be persisted");
            assertTrue(persistedSubscriptions != null && persistedSubscriptions >= 10, "Subscriptions must be persisted");
        }
    }

    private String avg(List<Long> list) {
        if (list == null || list.isEmpty()) return "0.00";
        return String.format("%.2f", list.stream().mapToLong(Long::longValue).average().orElse(0.0));
    }
}
