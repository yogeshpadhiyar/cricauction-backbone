package com.cricauction.modules.matchsetup.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StartInningsRequest {
    @NotNull(message = "Innings number is required")
    @Min(value = 1, message = "Innings number must be 1 or 2")
    private Integer inningsNumber;

    @NotBlank(message = "Batting team ID is required")
    private String battingTeamId;

    @NotBlank(message = "Bowling team ID is required")
    private String bowlingTeamId;

    @NotBlank(message = "Striker player ID is required")
    private String strikerPlayerId;

    @NotBlank(message = "Non-striker player ID is required")
    private String nonStrikerPlayerId;

    @NotBlank(message = "Opening bowler player ID is required")
    private String openingBowlerPlayerId;
}
