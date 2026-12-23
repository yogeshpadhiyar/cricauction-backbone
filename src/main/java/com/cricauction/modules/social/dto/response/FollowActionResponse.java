package com.cricauction.modules.social.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FollowActionResponse {
    private String followedUserId;
    private String followedUserName;
    private Boolean isFollowing;
}
