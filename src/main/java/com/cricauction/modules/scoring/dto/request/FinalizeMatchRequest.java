package com.cricauction.modules.scoring.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinalizeMatchRequest {
    @NotBlank(message = "Winner team ID is required")
    private String winnerTeamId;

    @NotBlank(message = "Win margin description is required")
    private String winMargin;

    private String playerOfTheMatchId;
    private String bestBatsmanId;
    private String bestBowlerId;
}
