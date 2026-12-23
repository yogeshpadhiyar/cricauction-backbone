package com.cricauction.modules.leaderboard.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MvpLeaderboardResponse {
    private String scope;
    private String city;
    private Integer myRank;
    private List<MvpRankItemDto> items;
    private PaginationDto pagination;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MvpRankItemDto {
        private Integer rank;
        private String userId;
        private String name;
        private String photo;
        private Integer mvpPoints;
        private Integer battingRuns;
        private Integer wickets;
        private Integer matches;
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
