package com.cricauction.modules.matchsetup.dto.request;

import com.cricauction.modules.matchsetup.dto.PowerplayOverRuleDto;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfigureMatchRulesRequest {
    @NotNull(message = "Total overs is required")
    @Min(value = 1, message = "Total overs must be at least 1")
    private Integer totalOvers;

    @NotNull(message = "Max overs per bowler is required")
    @Min(value = 1, message = "Max overs per bowler must be at least 1")
    private Integer maxOversPerBowler;

    @Builder.Default
    private String ballType = "LEATHER";

    private List<PowerplayOverRuleDto> powerplayOvers;

    @Builder.Default
    private Integer widePenaltyRuns = 1;

    @Builder.Default
    private Integer noBallPenaltyRuns = 1;

    @Builder.Default
    private Boolean freeHitEnabled = true;

    @Builder.Default
    private Boolean dlsApplicable = true;
}
