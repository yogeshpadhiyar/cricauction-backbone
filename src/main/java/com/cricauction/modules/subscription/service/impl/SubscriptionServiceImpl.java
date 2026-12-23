package com.cricauction.modules.subscription.service.impl;

import com.cricauction.modules.subscription.dto.request.*;
import com.cricauction.modules.subscription.dto.response.*;
import com.cricauction.modules.subscription.service.SubscriptionPersistenceService;
import com.cricauction.modules.subscription.service.SubscriptionQueryService;
import com.cricauction.modules.subscription.service.SubscriptionService;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionQueryService queryService;
    private final SubscriptionPersistenceService persistenceService;

    @Override
    public List<SubscriptionPlanResponse> listPlans() {
        return queryService.listPlans();
    }

    @Override
    public CreateOrderResponse createOrder(UserPrincipal currentUser, CreateOrderRequest request) {
        CreateOrderResponse response = persistenceService.createOrder(currentUser, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public VerifyPaymentResponse verifyPayment(UserPrincipal currentUser, VerifyPaymentRequest request) {
        VerifyPaymentResponse response = persistenceService.verifyPayment(currentUser, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public MySubscriptionStatusResponse getMyStatus(UserPrincipal currentUser) {
        return queryService.getMyStatus(currentUser);
    }

    @Override
    public void cancelRenewal(UserPrincipal currentUser) {
        persistenceService.cancelRenewal(currentUser);
        queryService.invalidateCache();
    }

    @Override
    public WebhookProcessedResponse processWebhook(String gateway, Map<String, Object> payload) {
        WebhookProcessedResponse response = persistenceService.processWebhook(gateway, payload);
        queryService.invalidateCache();
        return response;
    }
}
