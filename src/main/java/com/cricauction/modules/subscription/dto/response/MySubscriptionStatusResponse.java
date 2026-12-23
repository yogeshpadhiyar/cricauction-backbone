package com.cricauction.modules.subscription.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MySubscriptionStatusResponse {
    private Boolean isPro;
    private Instant validUntil;
    private List<String> featuresUnlocked;
}
