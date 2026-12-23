package com.cricauction.modules.discovery.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SuggestedPlayerResponse {
    private String userId;
    private String name;
    private String photo;
    private String city;
    private String playingRole;
    private Integer mutualFollowersCount;
    private String reason;
    private boolean isFollowing;
}
