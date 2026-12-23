package com.cricauction.modules.subscription.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateOrderResponse {
    private String orderId;
    private Integer amount;
    private String currency;
    private String gatewayKey;
}
