package com.cricauction.modules.analytics.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HeadToHeadResponse {
    private Integer totalMatches;
    private Integer team1Wins;
    private Integer team2Wins;
    private Integer ties;
    private Integer team1HighestScore;
    private Integer team2HighestScore;
    private String lastEncounterWinner;
}
