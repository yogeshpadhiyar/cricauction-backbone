package com.cricauction.modules.attendance.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OverrideAvailabilityRequest {
    @NotBlank(message = "Status is required (AVAILABLE, UNAVAILABLE, TENTATIVE)")
    private String status;

    private String overrideReason;
}
