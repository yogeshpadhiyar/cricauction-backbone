package com.cricauction.modules.tournamentformat.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NrrPredictorRequest {
    @NotNull(message = "Target team ID is required")
    private Long targetTeamId;

    private String upcomingMatchId;

    @Builder.Default
    private Boolean battingFirst = true;

    @NotNull(message = "Projected score is required")
    private Integer projectedScore;
}
