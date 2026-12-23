package com.cricauction.modules.badges.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BadgeDto {
    private String badgeId;
    private String name;
    private String description;
    private String category;
    private String icon;
    private String rarity;
    private Integer earnedCount;
}
