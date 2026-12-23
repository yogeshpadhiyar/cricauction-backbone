package com.cricauction.modules.dm.controller;

import com.cricauction.modules.auth.entity.enums.UserRole;
import com.cricauction.modules.dm.dto.request.BlockUserRequest;
import com.cricauction.modules.dm.dto.request.SendMessageRequest;
import com.cricauction.modules.dm.service.DmService;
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
public class DmConcurrency5000UsersActualDbTest {

    private static final int TOTAL_OPERATIONS = 5000;

    @Autowired
    private DmService dmService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("BENCHMARK: 5,000 Concurrent Operations Module 16 Direct Messaging on ACTUAL PostgreSQL DB")
    void execute5000DmBenchmarkActualDatabase() throws InterruptedException {
        log.info("================================================================================");
        log.info("STARTING BENCHMARK: 5,000 Concurrent Operations Module 16 APIs on ACTUAL PostgreSQL DB");
        log.info("Target DB: jdbc:postgresql://localhost:5432/cricauction");
        log.info("Concurrency: Virtual Thread Executor | Total Volume: 5,000 Operations");
        log.info("APIs: API 111 (Send DM), API 112 (Inbox), API 113 (Messages), API 114 (Mark Read), API 115 (Unread Count), API 116 (Delete/Unsend), API 117 (Block), API 118 (Unblock)");
        log.info("Patterns: Strategy 1 Read-Before-Write + Master Advisory Lock + Atomic Read Receipts + BoundedLruCache");
        log.info("================================================================================");

        // 1. Fetch user accounts from PostgreSQL
        List<Map<String, Object>> rawUserRows = jdbcTemplate.queryForList(
                "SELECT id, full_name, email, mobile FROM users ORDER BY id ASC LIMIT 2500"
        );
        assertTrue(rawUserRows.size() >= 100, "Need at least 100 users for messaging benchmark");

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

        // 2. Pre-seed 10 conversations and messages
        long runId = System.currentTimeMillis();
        List<String> seededConvIds = new ArrayList<>();
        List<String> seededMsgIds = new ArrayList<>();

        for (int i = 0; i < 10; i++) {
            UserPrincipal u1 = users.get(i);
            UserPrincipal u2 = users.get(i + 10);
            long minId = Math.min(u1.getId(), u2.getId());
            long maxId = Math.max(u1.getId(), u2.getId());
            String cId = "conv_seed_" + runId + "_" + i;
            String mId = "msg_seed_" + runId + "_" + i;

            jdbcTemplate.update(
                    "INSERT INTO dm_conversations (public_id, user1_id, user2_id, last_message_text, last_message_at, last_message_sender_id, created_at, updated_at) " +
                    "VALUES (?, ?, ?, 'Initial seed message', CURRENT_TIMESTAMP, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                    "ON CONFLICT (user1_id, user2_id) DO NOTHING",
                    cId, minId, maxId, u1.getId()
            );

            // Fetch actual publicId in case conversation was pre-existing
            String actualConvId = jdbcTemplate.queryForObject(
                    "SELECT public_id FROM dm_conversations WHERE user1_id = ? AND user2_id = ?",
                    String.class, minId, maxId
            );
            seededConvIds.add(actualConvId);

            Long convPk = jdbcTemplate.queryForObject(
                    "SELECT id FROM dm_conversations WHERE public_id = ?",
                    Long.class, actualConvId
            );

            jdbcTemplate.update(
                    "INSERT INTO dm_messages (public_id, conversation_id, sender_id, recipient_id, text, status, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, 'Hello from seed!', 'DELIVERED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                    "ON CONFLICT (public_id) DO NOTHING",
                    mId, convPk, u1.getId(), u2.getId()
            );
            seededMsgIds.add(mId);
        }

        // 3. Concurrent Execution with Virtual Threads
        CountDownLatch readyLatch = new CountDownLatch(TOTAL_OPERATIONS);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(TOTAL_OPERATIONS);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Long> latenciesMs = new CopyOnWriteArrayList<>();
        List<Long> sendLatencies = new CopyOnWriteArrayList<>();
        List<Long> inboxLatencies = new CopyOnWriteArrayList<>();
        List<Long> messagesLatencies = new CopyOnWriteArrayList<>();
        List<Long> markReadLatencies = new CopyOnWriteArrayList<>();
        List<Long> blockDeleteLatencies = new CopyOnWriteArrayList<>();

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
                        UserPrincipal sender = users.get(opIndex % 50);
                        UserPrincipal recipient = users.get(50 + (opIndex % 50));
                        String defaultConvId = seededConvIds.get(opIndex % seededConvIds.size());
                        String defaultMsgId = seededMsgIds.get(opIndex % seededMsgIds.size());

                        switch (group) {
                            case 0 -> {
                                // Group 0: Send Message (API 111) - 1,000 Ops
                                SendMessageRequest req = SendMessageRequest.builder()
                                        .recipientUserId("usr_" + recipient.getId())
                                        .text("Hey there, match inquiry #" + opIndex)
                                        .build();
                                var res = dmService.sendMessage(sender, req);
                                assertNotNull(res.getMessageId());
                                assertNotNull(res.getConversationId());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                sendLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 1 -> {
                                // Group 1: Inbox / List Conversations (API 112) - 1,000 Ops
                                var res = dmService.listConversations(sender, 1, 20);
                                assertNotNull(res.getItems());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                inboxLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 2 -> {
                                // Group 2: Get Conversation Messages (API 113) - 1,000 Ops
                                UserPrincipal participant = users.get(opIndex % 10);
                                var res = dmService.getConversationMessages(participant, defaultConvId, 1, 30);
                                assertNotNull(res.getItems());
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                messagesLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 3 -> {
                                // Group 3: Mark Read (API 114) & Unread Badge (API 115) - 1,000 Ops
                                if (opIndex % 2 == 0) {
                                    UserPrincipal participant = users.get(10 + (opIndex % 10));
                                    var readRes = dmService.markConversationAsRead(participant, defaultConvId);
                                    assertEquals(0, readRes.getUnreadCount());
                                } else {
                                    var badgeRes = dmService.getUnreadBadge(recipient);
                                    assertTrue(badgeRes.getTotalUnreadMessages() >= 0);
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                markReadLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                            case 4 -> {
                                // Group 4: Block / Unblock (APIs 117 & 118) & Unsend/Delete (API 116) - 1,000 Ops
                                int sub = opIndex % 2;
                                if (sub == 0) {
                                    // Block and unblock cycle with dedicated users
                                    UserPrincipal blocker = users.get(100 + (opIndex % 40));
                                    UserPrincipal target = users.get(140 + (opIndex % 40));
                                    dmService.blockUser(blocker, BlockUserRequest.builder().targetUserId("usr_" + target.getId()).build());
                                    dmService.unblockUser(blocker, "usr_" + target.getId());
                                } else {
                                    // Delete message sent in this run
                                    SendMessageRequest req = SendMessageRequest.builder()
                                            .recipientUserId("usr_" + recipient.getId())
                                            .text("Ephemeral message to delete " + opIndex)
                                            .build();
                                    var msgRes = dmService.sendMessage(sender, req);
                                    dmService.deleteMessage(sender, msgRes.getMessageId());
                                }
                                long duration = (System.nanoTime() - startNano) / 1_000_000;
                                blockDeleteLatencies.add(duration);
                                latenciesMs.add(duration);
                                successCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ex) {
                        failureCount.incrementAndGet();
                        log.error("Concurrent DM op {} failed: {}", opIndex, ex.getMessage(), ex);
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            log.info("All 5,000 DM tasks submitted. Awaiting worker threads readiness...");
            readyLatch.await(30, TimeUnit.SECONDS);

            log.info("FIRE! Releasing start gun for 5,000 concurrent DM operations...");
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
            log.info("BENCHMARK COMPLETED: 5,000 Concurrent Operations Module 16 Direct Messaging");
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
            log.info("Send Message (1k ops):       Avg = {} ms", String.format("%.2f", sendLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Inbox Query (1k ops):        Avg = {} ms", String.format("%.2f", inboxLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Messages History (1k ops):   Avg = {} ms", String.format("%.2f", messagesLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Mark Read / Badge (1k ops):  Avg = {} ms", String.format("%.2f", markReadLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("Block & Delete (1k ops):     Avg = {} ms", String.format("%.2f", blockDeleteLatencies.stream().mapToLong(Long::longValue).average().orElse(0.0)));
            log.info("================================================================================");
        }
    }
}
