package com.cricauction.modules.matchsetup.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchRulesResponse {
    private String matchId;
    private Integer totalOvers;
    private Integer maxBowlerOvers;
    private Boolean freeHitEnabled;
}
