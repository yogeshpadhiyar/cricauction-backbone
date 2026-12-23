package com.cricauction.modules.rainanddls.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordSuperOverDeliveryRequest {
    @NotNull(message = "Innings number is required")
    @Min(value = 1, message = "Innings must be 1 or 2")
    private Integer inningsNumber;

    @NotNull(message = "Ball number is required")
    @Min(value = 1, message = "Ball must be at least 1")
    private Integer ballNumber;

    @NotBlank(message = "Bowler ID is required")
    private String bowlerId;

    @NotBlank(message = "Striker ID is required")
    private String strikerId;

    @NotBlank(message = "Non-striker ID is required")
    private String nonStrikerId;

    @NotNull(message = "Runs off bat is required")
    @Min(value = 0, message = "Runs cannot be negative")
    private Integer runsOffBat;

    private String extraType;

    @Builder.Default
    private Integer extraRuns = 0;

    @Builder.Default
    private Boolean isWicket = false;
}
