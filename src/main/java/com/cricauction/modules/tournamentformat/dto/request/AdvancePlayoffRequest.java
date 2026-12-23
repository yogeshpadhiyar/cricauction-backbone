package com.cricauction.modules.tournamentformat.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdvancePlayoffRequest {
    @NotBlank(message = "Completed match ID is required")
    private String completedMatchId;

    @NotNull(message = "Winner team ID is required")
    private Long winnerTeamId;
}
