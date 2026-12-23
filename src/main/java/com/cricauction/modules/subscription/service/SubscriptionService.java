package com.cricauction.modules.subscription.service;

import com.cricauction.modules.subscription.dto.request.*;
import com.cricauction.modules.subscription.dto.response.*;
import com.cricauction.security.UserPrincipal;

import java.util.List;
import java.util.Map;

public interface SubscriptionService {

    /**
     * API 212: List Available Pro Subscription Plans
     */
    List<SubscriptionPlanResponse> listPlans();

    /**
     * API 213: Create Subscription Order (Payment Gateway)
     */
    CreateOrderResponse createOrder(UserPrincipal currentUser, CreateOrderRequest request);

    /**
     * API 214: Verify Subscription Payment & Activate Pro
     */
    VerifyPaymentResponse verifyPayment(UserPrincipal currentUser, VerifyPaymentRequest request);

    /**
     * API 215: Get Current User Pro Membership Status
     */
    MySubscriptionStatusResponse getMyStatus(UserPrincipal currentUser);

    /**
     * API 216: Cancel Pro Subscription Renewal
     */
    void cancelRenewal(UserPrincipal currentUser);

    /**
     * API 217: Payment Gateway Webhook Listener
     */
    WebhookProcessedResponse processWebhook(String gateway, Map<String, Object> payload);
}
