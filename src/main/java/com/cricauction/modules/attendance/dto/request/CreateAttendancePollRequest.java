package com.cricauction.modules.attendance.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAttendancePollRequest {
    @NotNull(message = "RSVP deadline is required")
    private Instant rsvpDeadline;

    @Builder.Default
    private String matchCallTime = "14:15";

    private String groundLocation;
    private String notes;
}
