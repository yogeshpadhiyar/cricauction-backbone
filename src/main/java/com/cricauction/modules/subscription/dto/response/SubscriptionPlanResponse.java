package com.cricauction.modules.subscription.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionPlanResponse {
    private String planId;
    private String name;
    private Integer priceInr;
    private String billingCycle;
    private Integer discountPercent;
    private List<String> features;
}
