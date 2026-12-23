package com.cricauction.modules.badges.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserBadgesResponse {
    private String userId;
    private String playerName;
    private Long totalEarned;
    private List<String> showcasedBadges;
    private List<EarnedBadgeDto> badges;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EarnedBadgeDto {
        private String badgeId;
        private String name;
        private String icon;
        private Instant earnedAt;
        private String trigger;
        private Boolean isShowcased;
    }
}
