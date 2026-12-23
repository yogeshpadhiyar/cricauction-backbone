package com.cricauction.modules.discovery.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerSearchResultResponse {
    private String userId;
    private String name;
    private String photo;
    private String city;
    private String playingRole;
    private String battingStyle;
    private Integer tournamentCount;
    private Integer careerRuns;
    private Integer careerWickets;
    private Integer mvpPoints;
    private boolean isFollowing;
}
