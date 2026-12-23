package com.cricauction.modules.rainanddls.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.rainanddls.dto.request.*;
import com.cricauction.modules.rainanddls.dto.response.*;
import com.cricauction.modules.rainanddls.service.RainAndDlsService;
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
@Tag(name = "Module 24: Rain Rules, DLS Method & Super Overs", description = "Endpoints for weather interruptions, DLS calculations, live par score, and Super Overs")
public class RainAndDlsController {

    private final RainAndDlsService rainAndDlsService;

    /**
     * API 166: Log Weather Interruption (Rain Delay)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/interruption/start", "/matches/{matchId}/interruption/start"})
    @Operation(summary = "API 166: Log Weather Interruption (Rain Delay)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<LogInterruptionResponse>> logInterruption(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody LogInterruptionRequest request) {
        LogInterruptionResponse response = rainAndDlsService.logInterruption(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Match halted due to rain", response));
    }

    /**
     * API 167: Apply DLS Target Recalculation
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/dls/recalculate", "/matches/{matchId}/dls/recalculate"})
    @Operation(summary = "API 167: Apply DLS Target Recalculation", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<DlsCalculationResponse>> applyDlsRecalculation(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody ApplyDlsRecalculationRequest request) {
        DlsCalculationResponse response = rainAndDlsService.applyDlsRecalculation(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("DLS calculation completed", response));
    }

    /**
     * API 168: Get Live DLS Par Score Table
     */
    @GetMapping({"/api/v1/matches/{matchId}/dls/par-score", "/matches/{matchId}/dls/par-score"})
    @Operation(summary = "API 168: Get Live DLS Par Score Table", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<DlsParScoreResponse>> getDlsParScore(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        DlsParScoreResponse response = rainAndDlsService.getDlsParScore(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 169: Initiate Super Over (Tied Match)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/super-over/start", "/matches/{matchId}/super-over/start"})
    @Operation(summary = "API 169: Initiate Super Over (Tied Match)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<InitiateSuperOverResponse>> initiateSuperOver(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody InitiateSuperOverRequest request) {
        InitiateSuperOverResponse response = rainAndDlsService.initiateSuperOver(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Super Over commenced", response));
    }

    /**
     * API 170: Record Super Over Delivery
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/super-over/deliveries", "/matches/{matchId}/super-over/deliveries"})
    @Operation(summary = "API 170: Record Super Over Delivery", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<RecordSuperOverDeliveryResponse>> recordSuperOverDelivery(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody RecordSuperOverDeliveryRequest request) {
        RecordSuperOverDeliveryResponse response = rainAndDlsService.recordSuperOverDelivery(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Super Over delivery logged", response));
    }

    /**
     * API 171: Conclude Super Over & Set Match Outcome
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/super-over/finalize", "/matches/{matchId}/super-over/finalize"})
    @Operation(summary = "API 171: Conclude Super Over & Set Match Outcome", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<FinalizeSuperOverResponse>> finalizeSuperOver(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        FinalizeSuperOverResponse response = rainAndDlsService.finalizeSuperOver(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success("Super Over finished", response));
    }
}
