package com.cricauction.modules.rainanddls.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApplyDlsRecalculationRequest {
    @NotNull(message = "Interrupted at over is required")
    private Double interruptedAtOver;

    @NotNull(message = "Wickets lost at stoppage is required")
    @Min(value = 0, message = "Wickets lost cannot be negative")
    private Integer wicketsLostAtStoppage;

    @NotNull(message = "Original overs is required")
    @Min(value = 1, message = "Original overs must be at least 1")
    private Integer originalOvers;

    @NotNull(message = "Revised overs is required")
    @Min(value = 1, message = "Revised overs must be at least 1")
    private Integer revisedOvers;

    @NotNull(message = "Team 1 total runs is required")
    @Min(value = 0, message = "Runs cannot be negative")
    private Integer team1TotalRuns;
}
