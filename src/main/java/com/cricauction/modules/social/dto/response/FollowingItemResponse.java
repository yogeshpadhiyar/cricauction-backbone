package com.cricauction.modules.social.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FollowingItemResponse {
    private String userId;
    private String fullName;
    private String profilePhoto;
    private String city;
    private String role;
    private Boolean isFollowingBack;
}
