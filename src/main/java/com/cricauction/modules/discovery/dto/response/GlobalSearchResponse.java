package com.cricauction.modules.discovery.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GlobalSearchResponse {
    private String query;
    private List<SearchPlayerDto> players;
    private List<SearchTeamDto> teams;
    private List<SearchTournamentDto> tournaments;
    private List<SearchGroundDto> grounds;
    private List<SearchClassifiedDto> classifieds;
    private List<SearchMarketplaceDto> marketplace;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SearchPlayerDto {
        private String userId;
        private String name;
        private String photo;
        private String city;
        private String playingRole;
        private long followersCount;
        private boolean isFollowing;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SearchTeamDto {
        private String teamId;
        private String name;
        private String logo;
        private String city;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SearchTournamentDto {
        private String tournamentId;
        private String name;
        private String location;
        private String format;
        private String status;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SearchGroundDto {
        private String groundId;
        private String name;
        private String city;
        private BigDecimal pricePerHour;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SearchClassifiedDto {
        private String postId;
        private String title;
        private String city;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SearchMarketplaceDto {
        private String listingId;
        private String title;
        private BigDecimal price;
        private String city;
    }
}
