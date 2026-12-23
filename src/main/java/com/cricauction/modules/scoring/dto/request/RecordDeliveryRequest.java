package com.cricauction.modules.scoring.dto.request;

import com.cricauction.modules.scoring.dto.DeliveryCoordinatesDto;
import com.cricauction.modules.scoring.dto.DismissalDto;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordDeliveryRequest {
    @NotNull(message = "Innings number is required")
    @Min(value = 1, message = "Innings must be at least 1")
    private Integer inningsNumber;

    @NotNull(message = "Over number is required")
    @Min(value = 0, message = "Over number must be 0 or greater")
    private Integer overNumber;

    @NotNull(message = "Ball number in over is required")
    @Min(value = 1, message = "Ball number must be at least 1")
    private Integer ballNumberInOver;

    @NotBlank(message = "Bowler ID is required")
    private String bowlerId;

    @NotBlank(message = "Striker ID is required")
    private String strikerId;

    @NotBlank(message = "Non-striker ID is required")
    private String nonStrikerId;

    @NotNull(message = "Runs off bat is required")
    @Min(value = 0, message = "Runs off bat cannot be negative")
    private Integer runsOffBat;

    private String extraType; // WIDE, NO_BALL, BYE, LEG_BYE, PENALTY, null

    @Builder.Default
    private Integer extraRuns = 0;

    @Builder.Default
    private Boolean isBoundary = false;

    private String boundaryType; // FOUR, SIX, null

    @Builder.Default
    private Boolean isWicket = false;

    private DismissalDto dismissal;

    private DeliveryCoordinatesDto coordinates;

    private Double ballSpeedKmph;
}
