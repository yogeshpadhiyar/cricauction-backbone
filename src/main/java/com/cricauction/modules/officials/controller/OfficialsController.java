package com.cricauction.modules.officials.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.officials.dto.request.*;
import com.cricauction.modules.officials.dto.response.*;
import com.cricauction.modules.officials.service.OfficialsService;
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

import java.util.List;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Module 26: Match Officials Management", description = "Endpoints for umpire/scorer assignment, ground check-in, match reports, certifications, and captain ratings")
public class OfficialsController {

    private final OfficialsService officialsService;

    /**
     * API 180: Assign Officials to Fixture
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/officials", "/matches/{matchId}/officials"})
    @Operation(summary = "API 180: Assign Officials to Fixture", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> assignOfficials(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody AssignOfficialsRequest request) {
        officialsService.assignOfficials(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Officials assigned and notified", null));
    }

    /**
     * API 181: Official Match Check-In (Ground Arrival)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/officials/check-in", "/matches/{matchId}/officials/check-in"})
    @Operation(summary = "API 181: Official Match Check-In (Ground Arrival)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> checkIn(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody OfficialCheckInRequest request) {
        officialsService.checkIn(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Check-in verified on ground", null));
    }

    /**
     * API 182: Submit Post-Match Fair Play & Pitch Report
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/officials/report", "/matches/{matchId}/officials/report"})
    @Operation(summary = "API 182: Submit Post-Match Fair Play & Pitch Report", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> submitReport(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody SubmitMatchReportRequest request) {
        officialsService.submitReport(currentUser, matchId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Official match report submitted", null));
    }

    /**
     * API 183: List My Officiating Assignments
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/officials/my-assignments", "/officials/my-assignments"})
    @Operation(summary = "API 183: List My Officiating Assignments", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<List<OfficialAssignmentResponse>>> getMyAssignments(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "status", required = false) String status) {
        List<OfficialAssignmentResponse> response = officialsService.getMyAssignments(currentUser, status);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 184: Register Official Credentials & Certification
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/officials/certifications", "/officials/certifications"})
    @Operation(summary = "API 184: Register Official Credentials & Certification", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> registerCertification(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody RegisterCertificationRequest request) {
        officialsService.registerCertification(currentUser, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Certification profile registered", null));
    }

    /**
     * API 185: Search Certified Match Officials
     */
    @GetMapping({"/api/v1/officials/directory", "/officials/directory"})
    @Operation(summary = "API 185: Search Certified Match Officials")
    public ResponseEntity<ApiResponse<OfficialDirectoryResponse>> searchOfficials(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        OfficialDirectoryResponse response = officialsService.searchOfficials(currentUser, city, type, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 186: Rate Official (Captain Feedback)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/officials/{officialId}/rating", "/matches/{matchId}/officials/{officialId}/rating"})
    @Operation(summary = "API 186: Rate Official (Captain Feedback)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> rateOfficial(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @PathVariable("officialId") @NotBlank @Size(max = 100) String officialId,
            @Valid @RequestBody RateOfficialRequest request) {
        officialsService.rateOfficial(currentUser, matchId, officialId, request);
        return ResponseEntity.ok(ApiResponse.success("Feedback submitted", null));
    }
}
