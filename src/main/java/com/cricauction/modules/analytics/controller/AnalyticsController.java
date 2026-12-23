package com.cricauction.modules.analytics.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.analytics.dto.response.*;
import com.cricauction.modules.analytics.service.AnalyticsService;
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

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Module 25: Visual Match Analytics", description = "Televised-style statistics: Manhattan graphs, Worm charts, Wagon Wheels, Pitch Maps, H2H, and MVP rankings")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    /**
     * API 172: Get Match Manhattan Graph (Over-by-Over Runs)
     */
    @GetMapping({"/api/v1/matches/{matchId}/analytics/manhattan", "/matches/{matchId}/analytics/manhattan"})
    @Operation(summary = "API 172: Get Match Manhattan Graph (Over-by-Over Runs)")
    public ResponseEntity<ApiResponse<ManhattanResponse>> getManhattan(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        ManhattanResponse response = analyticsService.getManhattan(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 173: Get Match Worm Graph (Comparative Cumulative Progression)
     */
    @GetMapping({"/api/v1/matches/{matchId}/analytics/worm", "/matches/{matchId}/analytics/worm"})
    @Operation(summary = "API 173: Get Match Worm Graph (Comparative Cumulative Progression)")
    public ResponseEntity<ApiResponse<WormResponse>> getWorm(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        WormResponse response = analyticsService.getWorm(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 174: Get Match Wagon Wheel (Field Scoring Zones)
     */
    @GetMapping({"/api/v1/matches/{matchId}/analytics/wagon-wheel", "/matches/{matchId}/analytics/wagon-wheel"})
    @Operation(summary = "API 174: Get Match Wagon Wheel (Field Scoring Zones)")
    public ResponseEntity<ApiResponse<WagonWheelResponse>> getWagonWheel(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @RequestParam(value = "playerId", required = false) String playerId,
            @RequestParam(value = "innings", required = false) Integer innings) {
        WagonWheelResponse response = analyticsService.getWagonWheel(currentUser, matchId, playerId, innings);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 175: Get Pitch Delivery Map (Bowler Pitching Lengths)
     */
    @GetMapping({"/api/v1/matches/{matchId}/analytics/pitch-map", "/matches/{matchId}/analytics/pitch-map"})
    @Operation(summary = "API 175: Get Pitch Delivery Map (Bowler Pitching Lengths)")
    public ResponseEntity<ApiResponse<PitchMapResponse>> getPitchMap(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId,
            @RequestParam(value = "bowlerId", required = false) String bowlerId) {
        PitchMapResponse response = analyticsService.getPitchMap(currentUser, matchId, bowlerId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 176: Get Match Partnerships Breakdown
     */
    @GetMapping({"/api/v1/matches/{matchId}/analytics/partnerships", "/matches/{matchId}/analytics/partnerships"})
    @Operation(summary = "API 176: Get Match Partnerships Breakdown")
    public ResponseEntity<ApiResponse<PartnershipsAnalyticsResponse>> getPartnerships(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        PartnershipsAnalyticsResponse response = analyticsService.getPartnerships(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 177: Get Head-to-Head (H2H) Team Matchup
     */
    @GetMapping({"/api/v1/analytics/head-to-head/teams", "/analytics/head-to-head/teams"})
    @Operation(summary = "API 177: Get Head-to-Head (H2H) Team Matchup")
    public ResponseEntity<ApiResponse<HeadToHeadResponse>> getHeadToHead(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam("team1Id") @NotBlank String team1Id,
            @RequestParam("team2Id") @NotBlank String team2Id) {
        HeadToHeadResponse response = analyticsService.getHeadToHead(currentUser, team1Id, team2Id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 178: Get Batter vs Bowler Matchup Face-Off
     */
    @GetMapping({"/api/v1/analytics/faceoff", "/analytics/faceoff"})
    @Operation(summary = "API 178: Get Batter vs Bowler Matchup Face-Off")
    public ResponseEntity<ApiResponse<FaceOffResponse>> getFaceOff(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam("batsmanId") @NotBlank String batsmanId,
            @RequestParam("bowlerId") @NotBlank String bowlerId) {
        FaceOffResponse response = analyticsService.getFaceOff(currentUser, batsmanId, bowlerId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 179: Get Real-Time Match MVP Points Breakdown
     */
    @GetMapping({"/api/v1/matches/{matchId}/mvp", "/matches/{matchId}/mvp"})
    @Operation(summary = "API 179: Get Real-Time Match MVP Points Breakdown")
    public ResponseEntity<ApiResponse<MvpPointsResponse>> getMvpPoints(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") @NotBlank @Size(max = 100) String matchId) {
        MvpPointsResponse response = analyticsService.getMvpPoints(currentUser, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
