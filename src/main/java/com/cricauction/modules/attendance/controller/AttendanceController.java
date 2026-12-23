package com.cricauction.modules.attendance.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.attendance.dto.request.*;
import com.cricauction.modules.attendance.dto.response.*;
import com.cricauction.modules.attendance.service.AttendanceService;
import com.cricauction.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Module 30: Team Attendance & Match RSVP Tracker", description = "Endpoints for match attendance polls, player RSVPs, attendance rosters, reminders, and exports")
public class AttendanceController {

    private final AttendanceService attendanceService;

    /**
     * API 206: Create Match Availability Poll
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/teams/{teamId}/matches/{matchId}/attendance/poll", "/teams/{teamId}/matches/{matchId}/attendance/poll"})
    @Operation(summary = "API 206: Create Match Availability Poll", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> createPoll(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("teamId") @NotBlank @Size(max = 100) String teamId,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody CreateAttendancePollRequest request) {
        attendanceService.createPoll(currentUser, teamId, matchId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Availability poll sent to all squad members", null));
    }

    /**
     * API 207: Player RSVP Submission (One-Tap Attendance)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/teams/{teamId}/matches/{matchId}/attendance/rsvp", "/teams/{teamId}/matches/{matchId}/attendance/rsvp"})
    @Operation(summary = "API 207: Player RSVP Submission", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> recordRsvp(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("teamId") @NotBlank @Size(max = 100) String teamId,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody PlayerRsvpRequest request) {
        attendanceService.recordRsvp(currentUser, teamId, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("RSVP recorded as " + request.getStatus(), null));
    }

    /**
     * API 208: Get Team Match Attendance Roster
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/teams/{teamId}/matches/{matchId}/attendance", "/teams/{teamId}/matches/{matchId}/attendance"})
    @Operation(summary = "API 208: Get Team Match Attendance Roster", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<TeamAttendanceRosterResponse>> getAttendanceRoster(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("teamId") @NotBlank @Size(max = 100) String teamId,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        TeamAttendanceRosterResponse response = attendanceService.getAttendanceRoster(currentUser, teamId, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 209: Send Push Ping to Unresponsive Players
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/teams/{teamId}/matches/{matchId}/attendance/remind", "/teams/{teamId}/matches/{matchId}/attendance/remind"})
    @Operation(summary = "API 209: Send Push Ping to Unresponsive Players", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<AttendanceRemindResponse>> sendReminders(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("teamId") @NotBlank @Size(max = 100) String teamId,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        AttendanceRemindResponse response = attendanceService.sendReminders(currentUser, teamId, matchId);
        return ResponseEntity.ok(ApiResponse.success("Reminder notification dispatched to " + response.getRemindedPlayerCount() + " players", response));
    }

    /**
     * API 210: Captain Override Player Availability
     */
    @PreAuthorize("isAuthenticated()")
    @PatchMapping({"/api/v1/teams/{teamId}/matches/{matchId}/attendance/{playerId}", "/teams/{teamId}/matches/{matchId}/attendance/{playerId}"})
    @Operation(summary = "API 210: Captain Override Player Availability", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> overrideAvailability(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("teamId") @NotBlank @Size(max = 100) String teamId,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @PathVariable("playerId") @NotBlank @Size(max = 100) String playerId,
            @Valid @RequestBody OverrideAvailabilityRequest request) {
        attendanceService.overrideAvailability(currentUser, teamId, matchId, playerId, request);
        return ResponseEntity.ok(ApiResponse.success("Player status updated", null));
    }

    /**
     * API 211: Export Attendance Sheet to PDF / WhatsApp Text
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/teams/{teamId}/matches/{matchId}/attendance/export", "/teams/{teamId}/matches/{matchId}/attendance/export"})
    @Operation(summary = "API 211: Export Attendance Sheet", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ExportAttendanceResponse>> exportAttendance(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("teamId") @NotBlank @Size(max = 100) String teamId,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        ExportAttendanceResponse response = attendanceService.exportAttendance(currentUser, teamId, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
