package com.cricauction.modules.officials.service;

import com.cricauction.modules.officials.dto.request.*;
import com.cricauction.modules.officials.dto.response.*;
import com.cricauction.security.UserPrincipal;

import java.util.List;

public interface OfficialsService {

    /**
     * API 180: Assign Officials to Fixture
     */
    void assignOfficials(UserPrincipal currentUser, String matchId, AssignOfficialsRequest request);

    /**
     * API 181: Official Match Check-In (Ground Arrival)
     */
    void checkIn(UserPrincipal currentUser, String matchId, OfficialCheckInRequest request);

    /**
     * API 182: Submit Post-Match Fair Play & Pitch Report
     */
    void submitReport(UserPrincipal currentUser, String matchId, SubmitMatchReportRequest request);

    /**
     * API 183: List My Officiating Assignments
     */
    List<OfficialAssignmentResponse> getMyAssignments(UserPrincipal currentUser, String status);

    /**
     * API 184: Register Official Credentials & Certification
     */
    void registerCertification(UserPrincipal currentUser, RegisterCertificationRequest request);

    /**
     * API 185: Search Certified Match Officials
     */
    OfficialDirectoryResponse searchOfficials(UserPrincipal currentUser, String city, String type, int page, int limit);

    /**
     * API 186: Rate Official (Captain Feedback)
     */
    void rateOfficial(UserPrincipal currentUser, String matchId, String officialId, RateOfficialRequest request);
}
