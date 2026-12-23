package com.cricauction.modules.scoring.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryCoordinatesDto {
    private Double wagonWheelAngleDegrees;
    private String wagonWheelZone;
    private Double wagonWheelDistanceMeters;
    private Double pitchMapX;
    private Double pitchMapY;
    private String pitchLength;
    private String pitchLine;
}
