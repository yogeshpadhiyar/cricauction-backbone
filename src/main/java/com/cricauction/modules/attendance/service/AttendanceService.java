package com.cricauction.modules.attendance.service;

import com.cricauction.modules.attendance.dto.request.*;
import com.cricauction.modules.attendance.dto.response.*;
import com.cricauction.security.UserPrincipal;

public interface AttendanceService {

    /**
     * API 206: Create Match Availability Poll
     */
    void createPoll(UserPrincipal currentUser, String teamId, String matchId, CreateAttendancePollRequest request);

    /**
     * API 207: Player RSVP Submission (One-Tap Attendance)
     */
    void recordRsvp(UserPrincipal currentUser, String teamId, String matchId, PlayerRsvpRequest request);

    /**
     * API 208: Get Team Match Attendance Roster
     */
    TeamAttendanceRosterResponse getAttendanceRoster(UserPrincipal currentUser, String teamId, String matchId);

    /**
     * API 209: Send Push Ping to Unresponsive Players
     */
    AttendanceRemindResponse sendReminders(UserPrincipal currentUser, String teamId, String matchId);

    /**
     * API 210: Captain Override Player Availability
     */
    void overrideAvailability(UserPrincipal currentUser, String teamId, String matchId, String playerId, OverrideAvailabilityRequest request);

    /**
     * API 211: Export Attendance Sheet to PDF / WhatsApp Text
     */
    ExportAttendanceResponse exportAttendance(UserPrincipal currentUser, String teamId, String matchId);
}
