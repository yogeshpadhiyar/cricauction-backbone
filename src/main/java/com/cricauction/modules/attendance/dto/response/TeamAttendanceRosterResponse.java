package com.cricauction.modules.attendance.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamAttendanceRosterResponse {
    private AttendanceSummary summary;
    private List<RosterEntry> roster;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AttendanceSummary {
        private Integer available;
        private Integer unavailable;
        private Integer tentative;
        private Integer pendingResponse;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RosterEntry {
        private String playerId;
        private String playerName;
        private String role;
        private String status;
        private Instant responseTime;
        private String note;
    }
}
