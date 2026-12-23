package com.cricauction.modules.social.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FollowerItemResponse {
    private String userId;
    private String fullName;
    private String profilePhoto;
    private String city;
    private String role;
    private Boolean isFollowingBack;
    private Instant followedSince;
}
