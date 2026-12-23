package com.cricauction.modules.milestones.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinalAwardsResponse {
    private AwardTeam champion;
    private AwardTeam runnerUp;
    private MvpAward playerOfTheTournament;
    private CapAward orangeCap;
    private CapAward purpleCap;
    private SixesAward maximumSixes;
    private FairPlayAward fairPlayAward;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AwardTeam {
        private Long teamId;
        private String name;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MvpAward {
        private String name;
        private Double mvpPoints;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CapAward {
        private String name;
        private Integer score;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SixesAward {
        private String name;
        private Integer sixes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FairPlayAward {
        private String team;
        private Double score;
    }
}
