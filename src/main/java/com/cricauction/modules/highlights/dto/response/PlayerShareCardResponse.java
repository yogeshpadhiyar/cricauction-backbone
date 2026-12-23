package com.cricauction.modules.highlights.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerShareCardResponse {
    private String shareCardUrl;
    private String deepLink;
    private Instant expiresAt;
}
