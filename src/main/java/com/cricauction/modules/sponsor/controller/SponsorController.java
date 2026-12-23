package com.cricauction.modules.sponsor.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.sponsor.dto.request.*;
import com.cricauction.modules.sponsor.dto.response.*;
import com.cricauction.modules.sponsor.service.SponsorService;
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
@Tag(name = "Module 29: Tournament Sponsor Management", description = "Endpoints for digital sponsorship decks, brand assets, telemetry, and ROI reporting")
public class SponsorController {

    private final SponsorService sponsorService;

    /**
     * API 200: Create Tournament Sponsor Tier & Listing
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/tournaments/{id}/sponsors", "/tournaments/{id}/sponsors"})
    @Operation(summary = "API 200: Create Tournament Sponsor Tier & Listing", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<CreateSponsorResponse>> createSponsor(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @Valid @RequestBody CreateSponsorRequest request) {
        CreateSponsorResponse response = sponsorService.createSponsor(currentUser, tournamentId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Sponsor created", response));
    }

    /**
     * API 201: Upload Sponsor Brand Assets (Logos & Banners)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/tournaments/{id}/sponsors/{sponsorId}/assets", "/tournaments/{id}/sponsors/{sponsorId}/assets"})
    @Operation(summary = "API 201: Upload Sponsor Brand Assets", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<UploadSponsorAssetsResponse>> uploadAssets(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @PathVariable("sponsorId") @NotBlank @Size(max = 100) String sponsorId,
            @RequestParam(value = "logoUrl", required = false) String logoUrl,
            @RequestParam(value = "bannerUrl", required = false) String bannerUrl) {
        UploadSponsorAssetsResponse response = sponsorService.uploadAssets(currentUser, tournamentId, sponsorId, logoUrl, bannerUrl);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 202: List Active Tournament Sponsors
     */
    @GetMapping({"/api/v1/tournaments/{id}/sponsors", "/tournaments/{id}/sponsors"})
    @Operation(summary = "API 202: List Active Tournament Sponsors")
    public ResponseEntity<ApiResponse<List<SponsorDetailResponse>>> listActiveSponsors(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId) {
        List<SponsorDetailResponse> response = sponsorService.listActiveSponsors(currentUser, tournamentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 203: Record Sponsor Impression / Click
     */
    @PostMapping({"/api/v1/sponsors/{sponsorId}/analytics", "/sponsors/{sponsorId}/analytics"})
    @Operation(summary = "API 203: Record Sponsor Impression / Click")
    public ResponseEntity<ApiResponse<Void>> recordAnalytics(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("sponsorId") @NotBlank @Size(max = 100) String sponsorId,
            @Valid @RequestBody RecordSponsorAnalyticsRequest request) {
        sponsorService.recordAnalytics(currentUser, sponsorId, request);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    /**
     * API 204: Get Sponsor ROI & Performance Report
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/tournaments/{id}/sponsors/{sponsorId}/report", "/tournaments/{id}/sponsors/{sponsorId}/report"})
    @Operation(summary = "API 204: Get Sponsor ROI & Performance Report", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<SponsorRoiReportResponse>> getSponsorReport(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @PathVariable("sponsorId") @NotBlank @Size(max = 100) String sponsorId) {
        SponsorRoiReportResponse response = sponsorService.getSponsorReport(currentUser, tournamentId, sponsorId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 205: Remove / Deactivate Sponsor
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping({"/api/v1/tournaments/{id}/sponsors/{sponsorId}", "/tournaments/{id}/sponsors/{sponsorId}"})
    @Operation(summary = "API 205: Remove / Deactivate Sponsor", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> deleteSponsor(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @PathVariable("sponsorId") @NotBlank @Size(max = 100) String sponsorId) {
        sponsorService.deleteSponsor(currentUser, tournamentId, sponsorId);
        return ResponseEntity.ok(ApiResponse.success("Sponsor removed", null));
    }
}
