package com.cricauction.modules.officials.service.impl;

import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.officials.dto.request.*;
import com.cricauction.modules.officials.dto.response.*;
import com.cricauction.modules.officials.service.OfficialsPersistenceService;
import com.cricauction.modules.officials.service.OfficialsQueryService;
import com.cricauction.modules.officials.service.OfficialsService;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OfficialsServiceImpl implements OfficialsService {

    private final OfficialsQueryService queryService;
    private final OfficialsPersistenceService persistenceService;

    @Override
    public void assignOfficials(UserPrincipal currentUser, String matchId, AssignOfficialsRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateOrganizer(match, currentUser);
        persistenceService.assignOfficials(match, request);
        queryService.invalidateOfficialsCache();
    }

    @Override
    public void checkIn(UserPrincipal currentUser, String matchId, OfficialCheckInRequest request) {
        Match match = queryService.findMatch(matchId);
        persistenceService.checkIn(match, currentUser, request);
        queryService.invalidateOfficialsCache();
    }

    @Override
    public void submitReport(UserPrincipal currentUser, String matchId, SubmitMatchReportRequest request) {
        Match match = queryService.findMatch(matchId);
        persistenceService.submitReport(match, currentUser, request);
        queryService.invalidateOfficialsCache();
    }

    @Override
    public List<OfficialAssignmentResponse> getMyAssignments(UserPrincipal currentUser, String status) {
        return queryService.getMyAssignments(currentUser, status);
    }

    @Override
    public void registerCertification(UserPrincipal currentUser, RegisterCertificationRequest request) {
        persistenceService.registerCertification(currentUser, request);
        queryService.invalidateOfficialsCache();
    }

    @Override
    public OfficialDirectoryResponse searchOfficials(UserPrincipal currentUser, String city, String type, int page, int limit) {
        return queryService.searchOfficials(city, type, page, limit);
    }

    @Override
    public void rateOfficial(UserPrincipal currentUser, String matchId, String officialId, RateOfficialRequest request) {
        Match match = queryService.findMatch(matchId);
        persistenceService.rateOfficial(match, currentUser, officialId, request);
        queryService.invalidateOfficialsCache();
    }
}
