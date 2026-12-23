package com.cricauction.modules.subscription.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebhookProcessedResponse {
    private String status;
}
