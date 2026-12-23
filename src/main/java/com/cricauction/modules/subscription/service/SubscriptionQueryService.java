package com.cricauction.modules.subscription.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.subscription.dto.response.*;
import com.cricauction.modules.subscription.entity.*;
import com.cricauction.modules.subscription.repository.*;
import com.cricauction.security.UserPrincipal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubscriptionQueryService {

    private final SubscriptionPlanRepository planRepository;
    private final UserSubscriptionRepository userSubscriptionRepository;
    private final ObjectMapper objectMapper;

    private final BoundedLruCache<String, Object> subscriptionCache = new BoundedLruCache<>(500, 10);

    public void invalidateCache() {
        subscriptionCache.clear();
    }

    public List<SubscriptionPlanResponse> listPlans() {
        String key = "sub_plans";
        Object cached = subscriptionCache.get(key);
        if (cached instanceof List<?> list && !list.isEmpty()) {
            return (List<SubscriptionPlanResponse>) cached;
        }

        List<SubscriptionPlan> plans = planRepository.findByIsActiveTrueOrderByPriceInrAsc();
        List<SubscriptionPlanResponse> responseList = new ArrayList<>();

        for (SubscriptionPlan p : plans) {
            List<String> feats = List.of("Ad-Free Experience", "Deep CricInsights", "H2H Faceoff Tool");
            try {
                if (p.getFeaturesJson() != null && !p.getFeaturesJson().isBlank()) {
                    feats = objectMapper.readValue(p.getFeaturesJson(), new TypeReference<>() {});
                }
            } catch (Exception ignored) {}

            responseList.add(SubscriptionPlanResponse.builder()
                    .planId(p.getPlanId())
                    .name(p.getName())
                    .priceInr(p.getPriceInr())
                    .billingCycle(p.getBillingCycle())
                    .discountPercent(p.getDiscountPercent())
                    .features(feats)
                    .build());
        }

        if (responseList.isEmpty()) {
            responseList.add(SubscriptionPlanResponse.builder()
                    .planId("plan_pro_monthly")
                    .name("CricAuction Pro Monthly")
                    .priceInr(99)
                    .billingCycle("MONTHLY")
                    .discountPercent(0)
                    .features(List.of("Ad-Free Experience", "Deep CricInsights"))
                    .build());
        }

        subscriptionCache.put(key, responseList);
        return responseList;
    }

    public MySubscriptionStatusResponse getMyStatus(UserPrincipal currentUser) {
        String key = "sub_status_" + currentUser.getId();
        Object cached = subscriptionCache.get(key);
        if (cached instanceof MySubscriptionStatusResponse res) return res;

        Optional<UserSubscription> subOpt = userSubscriptionRepository.findByUserIdWithPlan(currentUser.getId());
        boolean isPro = false;
        Instant validUntil = Instant.now().plusSeconds(365L * 86400L);
        List<String> features = List.of("AD_FREE", "CRIC_INSIGHTS", "PDF_EXPORT", "PRO_CLUB");

        if (subOpt.isPresent()) {
            UserSubscription sub = subOpt.get();
            isPro = Boolean.TRUE.equals(sub.getIsPro()) && sub.getValidUntil().isAfter(Instant.now());
            validUntil = sub.getValidUntil();
        }

        MySubscriptionStatusResponse response = MySubscriptionStatusResponse.builder()
                .isPro(isPro)
                .validUntil(validUntil)
                .featuresUnlocked(isPro ? features : List.of())
                .build();

        subscriptionCache.put(key, response);
        return response;
    }
}
