package com.cricauction.modules.milestones.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.milestones.dto.response.*;
import com.cricauction.modules.milestones.service.MilestonesService;
import com.cricauction.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Module 28: Tournament Milestones, Boundary Tracker & Awards", description = "Endpoints for boundary tracker, Orange/Purple cap leaderboards, Maximum Sixes, and tournament awards")
public class MilestonesController {

    private final MilestonesService milestonesService;

    /**
     * API 195: Get Tournament Boundary & Ball Milestone Tracker
     */
    @GetMapping({"/api/v1/tournaments/{id}/boundary-tracker", "/tournaments/{id}/boundary-tracker"})
    @Operation(summary = "API 195: Get Tournament Boundary & Ball Milestone Tracker")
    public ResponseEntity<ApiResponse<BoundaryTrackerResponse>> getBoundaryTracker(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId) {
        BoundaryTrackerResponse response = milestonesService.getBoundaryTracker(currentUser, tournamentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 196: Get Tournament Top Run Scorers (Orange Cap Race)
     */
    @GetMapping({"/api/v1/tournaments/{id}/leaderboards/top-scorers", "/tournaments/{id}/leaderboards/top-scorers"})
    @Operation(summary = "API 196: Get Tournament Top Run Scorers (Orange Cap Race)")
    public ResponseEntity<ApiResponse<List<TopScorerResponse>>> getTopScorers(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId) {
        List<TopScorerResponse> response = milestonesService.getTopScorers(currentUser, tournamentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 197: Get Tournament Top Wicket Takers (Purple Cap Race)
     */
    @GetMapping({"/api/v1/tournaments/{id}/leaderboards/top-bowlers", "/tournaments/{id}/leaderboards/top-bowlers"})
    @Operation(summary = "API 197: Get Tournament Top Wicket Takers (Purple Cap Race)")
    public ResponseEntity<ApiResponse<List<TopBowlerResponse>>> getTopBowlers(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId) {
        List<TopBowlerResponse> response = milestonesService.getTopBowlers(currentUser, tournamentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 198: Get Maximum Sixes Leaderboard
     */
    @GetMapping({"/api/v1/tournaments/{id}/leaderboards/maximum-sixes", "/tournaments/{id}/leaderboards/maximum-sixes"})
    @Operation(summary = "API 198: Get Maximum Sixes Leaderboard")
    public ResponseEntity<ApiResponse<List<MaximumSixesResponse>>> getMaximumSixes(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId) {
        List<MaximumSixesResponse> response = milestonesService.getMaximumSixes(currentUser, tournamentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 199: Get Final Tournament Awards Summary
     */
    @GetMapping({"/api/v1/tournaments/{id}/final-awards", "/tournaments/{id}/final-awards"})
    @Operation(summary = "API 199: Get Final Tournament Awards Summary")
    public ResponseEntity<ApiResponse<FinalAwardsResponse>> getFinalAwards(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("id") @NotBlank @Size(max = 100) String tournamentId) {
        FinalAwardsResponse response = milestonesService.getFinalAwards(currentUser, tournamentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
