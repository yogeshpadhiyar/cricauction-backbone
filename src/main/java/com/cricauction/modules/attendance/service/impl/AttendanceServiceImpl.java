package com.cricauction.modules.attendance.service.impl;

import com.cricauction.modules.attendance.dto.request.*;
import com.cricauction.modules.attendance.dto.response.*;
import com.cricauction.modules.attendance.service.AttendancePersistenceService;
import com.cricauction.modules.attendance.service.AttendanceQueryService;
import com.cricauction.modules.attendance.service.AttendanceService;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.team.entity.Team;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceQueryService queryService;
    private final AttendancePersistenceService persistenceService;

    @Override
    public void createPoll(UserPrincipal currentUser, String teamId, String matchId, CreateAttendancePollRequest request) {
        Team team = queryService.findTeam(teamId);
        Match match = queryService.findMatch(matchId);
        persistenceService.createPoll(team, match, currentUser, request);
        queryService.invalidateCache();
    }

    @Override
    public void recordRsvp(UserPrincipal currentUser, String teamId, String matchId, PlayerRsvpRequest request) {
        Team team = queryService.findTeam(teamId);
        Match match = queryService.findMatch(matchId);
        persistenceService.recordRsvp(team, match, currentUser, request);
        queryService.invalidateCache();
    }

    @Override
    public TeamAttendanceRosterResponse getAttendanceRoster(UserPrincipal currentUser, String teamId, String matchId) {
        return queryService.getAttendanceRoster(teamId, matchId);
    }

    @Override
    public AttendanceRemindResponse sendReminders(UserPrincipal currentUser, String teamId, String matchId) {
        Team team = queryService.findTeam(teamId);
        Match match = queryService.findMatch(matchId);
        return persistenceService.sendReminders(team, match);
    }

    @Override
    public void overrideAvailability(UserPrincipal currentUser, String teamId, String matchId, String playerId, OverrideAvailabilityRequest request) {
        Team team = queryService.findTeam(teamId);
        Match match = queryService.findMatch(matchId);
        persistenceService.overrideAvailability(team, match, playerId, request);
        queryService.invalidateCache();
    }

    @Override
    public ExportAttendanceResponse exportAttendance(UserPrincipal currentUser, String teamId, String matchId) {
        return queryService.exportAttendance(teamId, matchId);
    }
}
