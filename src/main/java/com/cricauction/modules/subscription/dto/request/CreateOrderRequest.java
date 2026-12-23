package com.cricauction.modules.subscription.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateOrderRequest {
    @NotBlank(message = "Plan ID is required")
    private String planId;

    @Builder.Default
    private String gateway = "RAZORPAY";
}
