package com.cricauction.modules.subscription.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.subscription.dto.request.*;
import com.cricauction.modules.subscription.dto.response.*;
import com.cricauction.modules.subscription.service.SubscriptionService;
import com.cricauction.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Module 31: CricAuction Pro Subscription & Monetization", description = "Endpoints for Pro memberships, payment orders, digital verification, feature unlocking, and webhooks")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    /**
     * API 212: List Available Pro Subscription Plans
     */
    @GetMapping({"/api/v1/subscriptions/plans", "/subscriptions/plans"})
    @Operation(summary = "API 212: List Available Pro Subscription Plans")
    public ResponseEntity<ApiResponse<List<SubscriptionPlanResponse>>> listPlans() {
        List<SubscriptionPlanResponse> response = subscriptionService.listPlans();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 213: Create Subscription Order (Payment Gateway)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/subscriptions/orders", "/subscriptions/orders"})
    @Operation(summary = "API 213: Create Subscription Order", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<CreateOrderResponse>> createOrder(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody CreateOrderRequest request) {
        CreateOrderResponse response = subscriptionService.createOrder(currentUser, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Subscription order created", response));
    }

    /**
     * API 214: Verify Subscription Payment & Activate Pro
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/subscriptions/verify", "/subscriptions/verify"})
    @Operation(summary = "API 214: Verify Subscription Payment & Activate Pro", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<VerifyPaymentResponse>> verifyPayment(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody VerifyPaymentRequest request) {
        VerifyPaymentResponse response = subscriptionService.verifyPayment(currentUser, request);
        return ResponseEntity.ok(ApiResponse.success("Welcome to CricAuction PRO!", response));
    }

    /**
     * API 215: Get Current User Pro Membership Status
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/subscriptions/my-status", "/subscriptions/my-status"})
    @Operation(summary = "API 215: Get Current User Pro Membership Status", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<MySubscriptionStatusResponse>> getMyStatus(
            @AuthenticationPrincipal UserPrincipal currentUser) {
        MySubscriptionStatusResponse response = subscriptionService.getMyStatus(currentUser);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 216: Cancel Pro Subscription Renewal
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/subscriptions/cancel", "/subscriptions/cancel"})
    @Operation(summary = "API 216: Cancel Pro Subscription Renewal", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> cancelRenewal(
            @AuthenticationPrincipal UserPrincipal currentUser) {
        subscriptionService.cancelRenewal(currentUser);
        return ResponseEntity.ok(ApiResponse.success("Auto-renewal canceled. Access remains active until subscription expiry.", null));
    }

    /**
     * API 217: Payment Gateway Webhook Listener
     */
    @PostMapping({"/api/v1/subscriptions/webhooks/{gateway}", "/subscriptions/webhooks/{gateway}"})
    @Operation(summary = "API 217: Payment Gateway Webhook Listener")
    public ResponseEntity<ApiResponse<WebhookProcessedResponse>> processWebhook(
            @PathVariable("gateway") String gateway,
            @RequestBody(required = false) Map<String, Object> payload) {
        WebhookProcessedResponse response = subscriptionService.processWebhook(gateway, payload != null ? payload : Map.of());
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
