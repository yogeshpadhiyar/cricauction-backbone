package com.cricauction.modules.subscription.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerifyPaymentResponse {
    private Boolean isPro;
    private String proTier;
    private Instant validUntil;
}
