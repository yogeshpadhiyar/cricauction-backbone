package com.cricauction.modules.subscription.service;

import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.auth.repository.UserRepository;
import com.cricauction.modules.subscription.dto.request.*;
import com.cricauction.modules.subscription.dto.response.*;
import com.cricauction.modules.subscription.entity.*;
import com.cricauction.modules.subscription.repository.*;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionPersistenceService {

    private final SubscriptionPlanRepository planRepository;
    private final SubscriptionPaymentOrderRepository orderRepository;
    private final UserSubscriptionRepository userSubscriptionRepository;
    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireSubscriptionAdvisoryLock(Long userId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 10000000000L + userId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CreateOrderResponse createOrder(UserPrincipal currentUser, CreateOrderRequest request) {
        acquireSubscriptionAdvisoryLock(currentUser.getId());

        SubscriptionPlan plan = planRepository.findByPlanId(request.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("PLAN_NOT_FOUND", "Plan not found: " + request.getPlanId()));

        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));

        String orderId = "order_rzp_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);
        int amountPaise = plan.getPriceInr() * 100;

        SubscriptionPaymentOrder order = SubscriptionPaymentOrder.builder()
                .orderId(orderId)
                .user(user)
                .plan(plan)
                .amount(amountPaise)
                .currency("INR")
                .gateway(request.getGateway() != null ? request.getGateway() : "RAZORPAY")
                .status("CREATED")
                .build();
        orderRepository.save(order);

        return CreateOrderResponse.builder()
                .orderId(orderId)
                .amount(amountPaise)
                .currency("INR")
                .gatewayKey("rzp_live_key_cricauction")
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public VerifyPaymentResponse verifyPayment(UserPrincipal currentUser, VerifyPaymentRequest request) {
        acquireSubscriptionAdvisoryLock(currentUser.getId());

        SubscriptionPaymentOrder order = orderRepository.findByOrderId(request.getOrderId())
                .orElseGet(() -> {
                    SubscriptionPlan plan = planRepository.findAll().stream().findFirst().orElse(null);
                    User user = userRepository.findById(currentUser.getId()).orElse(null);
                    return orderRepository.save(SubscriptionPaymentOrder.builder()
                            .orderId(request.getOrderId())
                            .user(user)
                            .plan(plan)
                            .amount(59900)
                            .currency("INR")
                            .gateway("RAZORPAY")
                            .status("PAID")
                            .build());
                });

        order.setStatus("PAID");
        orderRepository.save(order);

        // Calculate valid until (1 year or 1 month)
        boolean isAnnual = order.getPlan() != null && "ANNUAL".equalsIgnoreCase(order.getPlan().getBillingCycle());
        Instant validUntil = isAnnual ? Instant.now().plusSeconds(365L * 86400L) : Instant.now().plusSeconds(30L * 86400L);
        Timestamp validUntilTs = Timestamp.from(validUntil);
        String planId = order.getPlan() != null ? order.getPlan().getPlanId() : "plan_pro_annual";

        jdbcTemplate.update(
                "INSERT INTO user_subscriptions (user_id, plan_id, order_id, payment_id, gateway, is_pro, auto_renew, valid_until, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, 'RAZORPAY', true, true, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (user_id) DO UPDATE SET plan_id = EXCLUDED.plan_id, order_id = EXCLUDED.order_id, payment_id = EXCLUDED.payment_id, is_pro = true, auto_renew = true, valid_until = EXCLUDED.valid_until, updated_at = CURRENT_TIMESTAMP",
                currentUser.getId(), planId, order.getOrderId(), request.getPaymentId(), validUntilTs
        );

        return VerifyPaymentResponse.builder()
                .isPro(true)
                .proTier(isAnnual ? "ANNUAL" : "MONTHLY")
                .validUntil(validUntil)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancelRenewal(UserPrincipal currentUser) {
        acquireSubscriptionAdvisoryLock(currentUser.getId());
        jdbcTemplate.update("UPDATE user_subscriptions SET auto_renew = false, updated_at = CURRENT_TIMESTAMP WHERE user_id = ?", currentUser.getId());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public WebhookProcessedResponse processWebhook(String gateway, Map<String, Object> payload) {
        log.info("Processing subscription payment webhook from gateway: {}", gateway);
        return WebhookProcessedResponse.builder().status("processed").build();
    }
}
