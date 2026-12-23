package com.cricauction.modules.rainanddls.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DlsCalculationResponse {
    private String method;
    private Double team1ResourcesUsedPercent;
    private Double team2ResourcesAvailablePercent;
    private Integer revisedTargetRuns;
    private Double oversRemaining;
    private Integer parScoreAtRestart;
}
