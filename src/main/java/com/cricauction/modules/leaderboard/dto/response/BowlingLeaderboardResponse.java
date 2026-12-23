package com.cricauction.modules.leaderboard.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BowlingLeaderboardResponse {
    private String scope;
    private String city;
    private Integer myRank;
    private List<BowlingRankItemDto> items;
    private PaginationDto pagination;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BowlingRankItemDto {
        private Integer rank;
        private String userId;
        private String name;
        private String photo;
        private Integer wickets;
        private BigDecimal economy;
        private BigDecimal average;
        private Integer matches;
        private Integer mvpPoints;
        private Boolean isMe;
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
