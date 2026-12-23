package com.cricauction.modules.whitelabel.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.whitelabel.dto.request.*;
import com.cricauction.modules.whitelabel.dto.response.*;
import com.cricauction.modules.whitelabel.service.WhiteLabelService;
import com.cricauction.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Module 32: White-Label App & Broadcast Graphic Tickers", description = "Endpoints for custom league branding, live broadcast overlays, widgets, and PDF exports")
public class WhiteLabelController {

    private final WhiteLabelService whiteLabelService;

    /**
     * API 218: Configure White-Label Tournament App Branding
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping({"/api/v1/tournaments/{id}/white-label", "/tournaments/{id}/white-label"})
    @Operation(summary = "API 218: Configure White-Label Tournament App Branding", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ConfigureWhiteLabelResponse>> configureWhiteLabel(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @Valid @RequestBody ConfigureWhiteLabelRequest request) {
        ConfigureWhiteLabelResponse response = whiteLabelService.configureWhiteLabel(currentUser, tournamentId, request);
        return ResponseEntity.ok(ApiResponse.success("Branding configuration saved", response));
    }

    /**
     * API 219: Get Live Broadcast Stream Overlay Configuration (OBS / vMix)
     */
    @GetMapping({"/api/v1/matches/{matchId}/broadcast/overlay-config", "/matches/{matchId}/broadcast/overlay-config"})
    @Operation(summary = "API 219: Get Live Broadcast Stream Overlay Configuration")
    public ResponseEntity<ApiResponse<BroadcastOverlayConfigResponse>> getOverlayConfig(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        BroadcastOverlayConfigResponse response = whiteLabelService.getOverlayConfig(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 220: Get Embeddable Web Scorecard Widget Code
     */
    @GetMapping({"/api/v1/tournaments/{id}/embed-widget", "/tournaments/{id}/embed-widget"})
    @Operation(summary = "API 220: Get Embeddable Web Scorecard Widget Code")
    public ResponseEntity<ApiResponse<EmbedWidgetResponse>> getEmbedWidget(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId,
            @RequestParam(value = "theme", defaultValue = "dark") String theme,
            @RequestParam(value = "width", defaultValue = "100%") String width) {
        EmbedWidgetResponse response = whiteLabelService.getEmbedWidget(currentUser, tournamentId, theme, width);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 221: Trigger Live Broadcast Event Graphic (Fours, Sixes, Wicket)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/broadcast/trigger-graphic", "/matches/{matchId}/broadcast/trigger-graphic"})
    @Operation(summary = "API 221: Trigger Live Broadcast Event Graphic", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> triggerBroadcastGraphic(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody TriggerGraphicRequest request) {
        whiteLabelService.triggerBroadcastGraphic(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Broadcast overlay triggered", null));
    }

    /**
     * API 222: Generate Comprehensive Match PDF Report
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/matches/{matchId}/export/pdf", "/matches/{matchId}/export/pdf"})
    @Operation(summary = "API 222: Generate Comprehensive Match PDF Report", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<MatchPdfExportResponse>> exportMatchPdf(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        MatchPdfExportResponse response = whiteLabelService.exportMatchPdf(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 223: Generate Complete Tournament Summary PDF Booklet
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/tournaments/{id}/export/pdf-booklet", "/tournaments/{id}/export/pdf-booklet"})
    @Operation(summary = "API 223: Generate Complete Tournament Summary PDF Booklet", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<TournamentBookletPdfResponse>> exportTournamentBookletPdf(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId) {
        TournamentBookletPdfResponse response = whiteLabelService.exportTournamentBookletPdf(currentUser, tournamentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
