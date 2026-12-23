package com.cricauction.modules.leaderboard.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuctionLeaderboardResponse {
    private String scope;
    private String city;
    private String period;
    private List<AuctionRankItemDto> items;
    private PaginationDto pagination;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AuctionRankItemDto {
        private Integer rank;
        private String userId;
        private String name;
        private String photo;
        private Long highestSoldPrice;
        private Long basePrice;
        private BigDecimal multiplier;
        private String boughtByTeam;
        private String tournamentName;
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
