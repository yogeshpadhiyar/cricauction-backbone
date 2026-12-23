package com.cricauction.modules.officials.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfficialAssignmentResponse {
    private String matchId;
    private String tournamentName;
    private String role;
    private Instant scheduledAt;
    private String venue;
    private Boolean isCheckedIn;
}
