package com.cricauction.modules.scoring.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.scoring.dto.request.*;
import com.cricauction.modules.scoring.dto.response.*;
import com.cricauction.modules.scoring.service.ScoringService;
import com.cricauction.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
@Tag(name = "Module 23: Professional Ball-by-Ball Scoring Engine", description = "Endpoints for granular delivery scoring, wickets, undos, over completions, commentary, and match finalization")
public class ScoringController {

    private final ScoringService scoringService;

    /**
     * API 156: Record Granular Delivery (Ball Entry)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/deliveries", "/matches/{matchId}/deliveries"})
    @Operation(summary = "API 156: Record Granular Delivery (Ball Entry)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<RecordDeliveryResponse>> recordDelivery(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody RecordDeliveryRequest request) {
        RecordDeliveryResponse response = scoringService.recordDelivery(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Delivery logged", response));
    }

    /**
     * API 157: Record Wicket Delivery
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/deliveries/wicket", "/matches/{matchId}/deliveries/wicket"})
    @Operation(summary = "API 157: Record Wicket Delivery", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<RecordWicketResponse>> recordWicket(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody RecordWicketRequest request) {
        RecordWicketResponse response = scoringService.recordWicket(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Wicket recorded", response));
    }

    /**
     * API 158: Undo Last Delivery
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/deliveries/undo", "/matches/{matchId}/deliveries/undo"})
    @Operation(summary = "API 158: Undo Last Delivery", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<UndoDeliveryResponse>> undoDelivery(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        UndoDeliveryResponse response = scoringService.undoDelivery(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success("Last delivery reverted successfully", response));
    }

    /**
     * API 159: Edit Historical Delivery in Over
     */
    @PreAuthorize("isAuthenticated()")
    @PatchMapping({"/api/v1/matches/{matchId}/deliveries/{deliveryId}", "/matches/{matchId}/deliveries/{deliveryId}"})
    @Operation(summary = "API 159: Edit Historical Delivery in Over", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> editDelivery(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @PathVariable("deliveryId") @NotBlank @Size(max = 100) String deliveryId,
            @Valid @RequestBody EditHistoricalDeliveryRequest request) {
        scoringService.editDelivery(currentUser, matchId, deliveryId, request);
        return ResponseEntity.ok(ApiResponse.success("Delivery corrected and scorecard reconciled", null));
    }

    /**
     * API 160: Complete Over & Select Next Bowler
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/overs/complete", "/matches/{matchId}/overs/complete"})
    @Operation(summary = "API 160: Complete Over & Select Next Bowler", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<CompleteOverResponse>> completeOver(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody CompleteOverRequest request) {
        CompleteOverResponse response = scoringService.completeOver(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Over completed", response));
    }

    /**
     * API 161: Retire Batsman (Hurt / Out)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/batsman/retire", "/matches/{matchId}/batsman/retire"})
    @Operation(summary = "API 161: Retire Batsman (Hurt / Out)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<RetireBatsmanResponse>> retireBatsman(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody RetireBatsmanRequest request) {
        RetireBatsmanResponse response = scoringService.retireBatsman(currentUser, matchId, request);
        String msg = "RETIRED_HURT".equalsIgnoreCase(request.getRetirementType()) ? "Batsman marked as Retired Hurt" : "Batsman marked as Retired Out";
        return ResponseEntity.ok(ApiResponse.success(msg, response));
    }

    /**
     * API 162: Add Commentator Delivery Note
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/deliveries/{deliveryId}/commentary", "/matches/{matchId}/deliveries/{deliveryId}/commentary"})
    @Operation(summary = "API 162: Add Commentator Delivery Note", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> addCommentary(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @PathVariable("deliveryId") @NotBlank @Size(max = 100) String deliveryId,
            @Valid @RequestBody AddCommentaryNoteRequest request) {
        scoringService.addCommentary(currentUser, matchId, deliveryId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Commentary note appended", null));
    }

    /**
     * API 163: Conclude Innings
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/innings/{inningsNumber}/conclude", "/matches/{matchId}/innings/{inningsNumber}/conclude"})
    @Operation(summary = "API 163: Conclude Innings", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ConcludeInningsResponse>> concludeInnings(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @PathVariable("inningsNumber") @NotNull @Min(1) Integer inningsNumber,
            @Valid @RequestBody ConcludeInningsRequest request) {
        ConcludeInningsResponse response = scoringService.concludeInnings(currentUser, matchId, inningsNumber, request);
        return ResponseEntity.ok(ApiResponse.success("Innings " + inningsNumber + " concluded", response));
    }

    /**
     * API 164: End Match & Declare Winner
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/finalize", "/matches/{matchId}/finalize"})
    @Operation(summary = "API 164: End Match & Declare Winner", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<FinalizeMatchResponse>> finalizeMatch(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @Valid @RequestBody FinalizeMatchRequest request) {
        FinalizeMatchResponse response = scoringService.finalizeMatch(currentUser, matchId, request);
        return ResponseEntity.ok(ApiResponse.success("Match finalized and points table updated", response));
    }

    /**
     * API 165: Live Match State Snapshot (Full Sync)
     */
    @GetMapping({"/api/v1/matches/{matchId}/live-state", "/matches/{matchId}/live-state"})
    @Operation(summary = "API 165: Live Match State Snapshot (Full Sync)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<LiveMatchStateResponse>> getLiveMatchState(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        LiveMatchStateResponse response = scoringService.getLiveMatchState(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
