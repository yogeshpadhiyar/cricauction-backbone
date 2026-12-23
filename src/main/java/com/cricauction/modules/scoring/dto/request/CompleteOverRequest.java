package com.cricauction.modules.scoring.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompleteOverRequest {
    @NotNull(message = "Completed over number is required")
    @Min(value = 0, message = "Over number must be 0 or greater")
    private Integer completedOverNumber;

    @NotBlank(message = "Next bowler ID is required")
    private String nextBowlerPlayerId;
}
