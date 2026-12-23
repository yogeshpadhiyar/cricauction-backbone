package com.cricauction.modules.tournamentformat.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroupStandingsResponse {
    private String group;
    private List<TeamStandingEntry> teams;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TeamStandingEntry {
        private Integer rank;
        private Long teamId;
        private String teamName;
        private Integer played;
        private Integer won;
        private Integer lost;
        private Integer tied;
        private Integer nr;
        private Integer points;
        private Integer forRuns;
        private String forOvers;
        private Integer againstRuns;
        private String againstOvers;
        private String nrr;
        private String qualificationStatus;
    }
}
