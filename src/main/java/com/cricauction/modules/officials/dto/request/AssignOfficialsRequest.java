package com.cricauction.modules.officials.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignOfficialsRequest {
    @NotBlank(message = "Main Umpire user ID is required")
    private String mainUmpireUserId;

    private String legUmpireUserId;
    private String thirdUmpireUserId;
    private String officialScorerUserId;
}
