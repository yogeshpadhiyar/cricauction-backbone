package com.cricauction.modules.scoring.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RetireBatsmanRequest {
    @NotBlank(message = "Player ID is required")
    private String playerId;

    @NotBlank(message = "Retirement type is required (RETIRED_HURT, RETIRED_OUT)")
    private String retirementType;

    private String incomingBatsmanId;
}
