package com.cricauction.modules.badges.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluateBadgeResponse {
    private List<AwardedBadgeDto> newBadgesAwarded;
    private Long totalBadgesNow;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AwardedBadgeDto {
        private String badgeId;
        private String name;
    }
}
