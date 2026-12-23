package com.cricauction.modules.scoring.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConcludeInningsResponse {
    private Integer inningsNumber;
    private Integer totalRuns;
    private Integer totalWickets;
    private String totalOvers;
    private Integer targetRuns;
    private Double requiredRunRate;
}
