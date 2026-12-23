package com.cricauction.modules.officials.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfficialCheckInRequest {
    @NotBlank(message = "Role is required (MAIN_UMPIRE, LEG_UMPIRE, THIRD_UMPIRE, OFFICIAL_SCORER)")
    private String role;

    @NotNull(message = "Latitude is required")
    private Double latitude;

    @NotNull(message = "Longitude is required")
    private Double longitude;
}
