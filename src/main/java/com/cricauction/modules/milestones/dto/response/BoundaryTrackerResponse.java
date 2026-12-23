package com.cricauction.modules.milestones.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BoundaryTrackerResponse {
    private Integer totalMatchesPlayed;
    private Integer totalRunsScored;
    private Integer totalFours;
    private Integer totalSixes;
    private Integer centuriesCount;
    private Integer fiftiesCount;
    private Integer hatTricksCount;
    private Integer maidensCount;
    private TeamTotalScore highestTeamTotal;
    private TeamTotalScore lowestTeamTotal;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TeamTotalScore {
        private Integer score;
        private String team;
    }
}
