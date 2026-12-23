package com.cricauction.modules.matchsetup.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.matchsetup.dto.request.*;
import com.cricauction.modules.matchsetup.dto.response.*;
import com.cricauction.modules.matchsetup.service.MatchSetupService;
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
@Tag(name = "Module 22: Match Setup, Toss & Playing XI Lineups", description = "Endpoints for pre-match setup, coin toss, Playing XI lineups, guest players, and rules")
public class MatchSetupController {

    private final MatchSetupService matchSetupService;

    /**
     * API 148: Submit Team Playing XI & Substitutes
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/teams/{teamId}/lineup", "/matches/{matchId}/teams/{teamId}/lineup"})
    @Operation(summary = "API 148: Submit Team Playing XI & Substitutes", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<SubmitLineupResponse>> submitLineup(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @PathVariable("teamId") @NotBlank @Size(max = 100) String teamId,
            @Valid @RequestBody SubmitLineupRequest request) {
        SubmitLineupResponse response = matchSetupService.submitLineup(currentUser, matchId, teamId, request);
        return ResponseEntity.ok(ApiResponse.success("Playing XI and substitutes locked successfully", response));
    }

    /**
     * API 149: Add Guest / Unregistered Player to Match Lineup
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/teams/{teamId}/guest-player", "/matches/{matchId}/teams/{teamId}/guest-player"})
    @Operation(summary = "API 149: Add Guest / Unregistered Player to Match Lineup", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<GuestPlayerResponse>> addGuestPlayer(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @PathVariable("teamId") @NotBlank @Size(max = 100) String teamId,
            @Valid @RequestBody AddGuestPlayerRequest request) {
        GuestPlayerResponse response = matchSetupService.addGuestPlayer(currentUser, matchId, teamId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Guest player added to team match roster", response));
    }

    /**
     * API 150: Trigger Virtual Coin Toss
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/toss/flip", "/matches/{matchId}/toss/flip"})
    @Operation(summary = "API 150: Trigger Virtual Coin Toss", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<TossFlipResponse>> triggerToss(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody TriggerTossRequest request) {
        TossFlipResponse response = matchSetupService.triggerToss(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Coin toss completed", response));
    }

    /**
     * API 151: Record Toss Decision & Conditions
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/toss/decision", "/matches/{matchId}/toss/decision"})
    @Operation(summary = "API 151: Record Toss Decision & Conditions", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<RecordTossDecisionResponse>> recordTossDecision(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody RecordTossDecisionRequest request) {
        RecordTossDecisionResponse response = matchSetupService.recordTossDecision(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Toss decision recorded", response));
    }

    /**
     * API 152: Configure Custom Match Rules & Overs Limit
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping({"/api/v1/matches/{matchId}/rules", "/matches/{matchId}/rules"})
    @Operation(summary = "API 152: Configure Custom Match Rules & Overs Limit", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<MatchRulesResponse>> configureMatchRules(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody ConfigureMatchRulesRequest request) {
        MatchRulesResponse response = matchSetupService.configureMatchRules(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Match rules configured", response));
    }

    /**
     * API 153: Initialize Match Innings (Opening Players)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/innings/start", "/matches/{matchId}/innings/start"})
    @Operation(summary = "API 153: Initialize Match Innings (Opening Players)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<StartInningsResponse>> startInnings(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody StartInningsRequest request) {
        StartInningsResponse response = matchSetupService.startInnings(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Innings " + response.getInningsNumber() + " started", response));
    }

    /**
     * API 154: Substitute Player During Live Match
     */
    @PreAuthorize("isAuthenticated()")
    @PatchMapping({"/api/v1/matches/{matchId}/substitute", "/matches/{matchId}/substitute"})
    @Operation(summary = "API 154: Substitute Player During Live Match", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<SubstitutePlayerResponse>> substitutePlayer(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody SubstitutePlayerRequest request) {
        SubstitutePlayerResponse response = matchSetupService.substitutePlayer(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Impact Player introduced successfully", response));
    }

    /**
     * API 155: Get Pre-Match Lineup & Toss Summary
     */
    @GetMapping({"/api/v1/matches/{matchId}/pre-match-summary", "/matches/{matchId}/pre-match-summary"})
    @Operation(summary = "API 155: Get Pre-Match Lineup & Toss Summary", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PreMatchSummaryResponse>> getPreMatchSummary(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        PreMatchSummaryResponse response = matchSetupService.getPreMatchSummary(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
