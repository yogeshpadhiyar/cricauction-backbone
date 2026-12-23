package com.cricauction.modules.leaderboard.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BattingLeaderboardResponse {
    private String scope;
    private String city;
    private String format;
    private String period;
    private Integer myRank;
    private List<BattingRankItemDto> items;
    private PaginationDto pagination;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BattingRankItemDto {
        private Integer rank;
        private String userId;
        private String name;
        private String photo;
        private String city;
        private Integer runs;
        private BigDecimal average;
        private BigDecimal strikeRate;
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
