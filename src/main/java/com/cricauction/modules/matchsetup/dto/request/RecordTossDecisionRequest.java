package com.cricauction.modules.matchsetup.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordTossDecisionRequest {
    @NotBlank(message = "Toss winner team ID is required")
    private String tossWinnerTeamId;

    @NotBlank(message = "Election (BAT or BOWL) is required")
    private String electedTo;

    private String pitchCondition;
    private String weatherCondition;
    private String groundCondition;
}
