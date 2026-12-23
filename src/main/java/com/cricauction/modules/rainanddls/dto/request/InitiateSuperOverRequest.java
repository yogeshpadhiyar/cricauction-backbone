package com.cricauction.modules.rainanddls.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InitiateSuperOverRequest {
    @NotBlank(message = "Batting first team ID is required")
    private String battingFirstTeamId;

    @NotBlank(message = "Bowling first team ID is required")
    private String bowlingFirstTeamId;

    private String strikerPlayerId;
    private String nonStrikerPlayerId;
    private String bowlerPlayerId;
}
