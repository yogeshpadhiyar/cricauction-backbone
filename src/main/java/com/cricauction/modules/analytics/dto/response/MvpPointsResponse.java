package com.cricauction.modules.analytics.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MvpPointsResponse {
    private LeaderInfo leader;
    private List<RankingEntry> rankings;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LeaderInfo {
        private String playerId;
        private String name;
        private Double totalPoints;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RankingEntry {
        private Integer rank;
        private String playerId;
        private String name;
        private Double battingPoints;
        private Double bowlingPoints;
        private Double fieldingPoints;
        private Double totalPoints;
    }
}
