package com.cricauction.modules.matchsetup.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PreMatchSummaryResponse {
    private String matchId;
    private TossInfo toss;
    private ConditionInfo conditions;
    private RuleInfo rules;
    private TeamsInfo teams;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TossInfo {
        private String winner;
        private String decision;
        private String summary;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ConditionInfo {
        private String pitch;
        private String weather;
        private String ground;
        private String ball;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RuleInfo {
        private Integer totalOvers;
        private Integer maxOversPerBowler;
        private Boolean freeHitEnabled;
        private Boolean dlsApplicable;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TeamsInfo {
        private TeamDetail team1;
        private TeamDetail team2;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TeamDetail {
        private String id;
        private String name;
        private String captain;
        private String wicketKeeper;
        private List<PlayerEntry> playingXi;
        private List<PlayerEntry> substitutes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PlayerEntry {
        private String id;
        private String name;
        private String role;
        private Boolean isGuest;
    }
}
