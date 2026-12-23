package com.cricauction.modules.leaderboard.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamLeaderboardResponse {
    private String scope;
    private String city;
    private List<TeamRankItemDto> items;
    private PaginationDto pagination;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TeamRankItemDto {
        private Integer rank;
        private String teamId;
        private String teamName;
        private String logo;
        private Integer tournamentsWon;
        private Integer matchesWon;
        private Integer matchesPlayed;
        private BigDecimal winPercentage;
        private Integer totalMvpPoints;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PaginationDto {
        private int page;
        private int limit;
        private long total;
        private boolean hasNext;
    }
}
