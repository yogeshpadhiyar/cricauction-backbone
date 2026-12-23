package com.cricauction.modules.careerstats.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShareCardResponse {
    private String shareCardUrl;
    private String deepLink;
    private Instant expiresAt;
}
