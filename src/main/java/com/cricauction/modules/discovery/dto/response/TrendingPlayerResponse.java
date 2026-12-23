package com.cricauction.modules.discovery.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrendingPlayerResponse {
    private String userId;
    private String name;
    private String photo;
    private String city;
    private String playingRole;
    private Integer recentRuns;
    private Integer trendScore;
    private Integer mvpPoints;
}
