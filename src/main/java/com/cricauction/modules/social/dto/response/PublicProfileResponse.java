package com.cricauction.modules.social.dto.response;

import lombok.*;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PublicProfileResponse {
    private String userId;
    private String fullName;
    private String profilePhoto;
    private String city;
    private String playingRole;
    private String battingStyle;
    private String bowlingStyle;
    private Integer jerseyNumber;
    private String bio;
    private Boolean isFollowing;
    private Boolean isFollowedByThem;
    private Long followersCount;
    private Long followingCount;
    private Integer tournamentsPlayed;
    private List<Map<String, Object>> recentBadges;
    private Map<String, Object> careerHighlights;
}
