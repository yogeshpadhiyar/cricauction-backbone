package com.cricauction.modules.scoring.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EditHistoricalDeliveryRequest {
    @NotNull(message = "Corrected runs off bat is required")
    @Min(value = 0, message = "Corrected runs off bat cannot be negative")
    private Integer correctedRunsOffBat;

    private String correctedExtraType;

    @Builder.Default
    private Integer correctedExtraRuns = 0;
}
