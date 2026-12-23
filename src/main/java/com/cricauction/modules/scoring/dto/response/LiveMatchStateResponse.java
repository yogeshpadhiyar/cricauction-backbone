package com.cricauction.modules.scoring.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LiveMatchStateResponse {
    private String matchId;
    private String status;
    private Integer currentInnings;
    private TeamInningScore team1Score;
    private TeamInningScore team2Score;
    private ActiveBatsmanInfo striker;
    private ActiveBatsmanInfo nonStriker;
    private ActiveBowlerInfo bowler;
    private ActivePartnershipInfo partnership;
    private List<RecentDeliveryInfo> recentDeliveries;
    private Integer targetRuns;
    private Double crr;
    private Double rrr;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TeamInningScore {
        private String teamId;
        private String teamName;
        private Integer runs;
        private Integer wickets;
        private String overs;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ActiveBatsmanInfo {
        private String id;
        private String name;
        private Integer runs;
        private Integer balls;
        private Integer fours;
        private Integer sixes;
        private Double strikeRate;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ActiveBowlerInfo {
        private String id;
        private String name;
        private String overs;
        private Integer maidens;
        private Integer runs;
        private Integer wickets;
        private Double economyRate;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ActivePartnershipInfo {
        private Integer wicket;
        private Integer runs;
        private Integer balls;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RecentDeliveryInfo {
        private String deliveryId;
        private String overBall;
        private Integer runs;
        private String extra;
        private Boolean isWicket;
        private String commentary;
    }
}
