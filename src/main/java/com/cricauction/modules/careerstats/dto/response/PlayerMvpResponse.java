package com.cricauction.modules.careerstats.dto.response;

import lombok.*;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerMvpResponse {
    private String userId;
    private String playerName;
    private Integer mvpPoints;
    private Map<String, Object> rankings;
    private PointsBreakdownDto pointsBreakdown;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PointsBreakdownDto {
        private Integer battingPoints;
        private Integer bowlingPoints;
        private Integer fieldingPoints;
    }
}
