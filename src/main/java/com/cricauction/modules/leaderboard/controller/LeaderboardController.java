package com.cricauction.modules.leaderboard.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.leaderboard.dto.response.*;
import com.cricauction.modules.leaderboard.service.LeaderboardService;
import com.cricauction.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Module 13: Leaderboards — City / State / National", description = "Endpoints for geographic player and team leaderboards across batting, bowling, MVP, teams, and auction purchases")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    /**
     * API 87: Get Player Batting Leaderboard
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/leaderboards/batting", "/leaderboards/batting"})
    @Operation(summary = "API 87: Get Player Batting Leaderboard", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<BattingLeaderboardResponse>> getBattingLeaderboard(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "scope", defaultValue = "city") String scope,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "format", defaultValue = "T20") String format,
            @RequestParam(value = "period", defaultValue = "thisMonth") String period,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        BattingLeaderboardResponse response = leaderboardService.getBattingLeaderboard(currentUser, scope, city, state, format, period, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 88: Get Player Bowling Leaderboard
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/leaderboards/bowling", "/leaderboards/bowling"})
    @Operation(summary = "API 88: Get Player Bowling Leaderboard", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<BowlingLeaderboardResponse>> getBowlingLeaderboard(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "scope", defaultValue = "city") String scope,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "format", defaultValue = "T20") String format,
            @RequestParam(value = "period", defaultValue = "thisMonth") String period,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        BowlingLeaderboardResponse response = leaderboardService.getBowlingLeaderboard(currentUser, scope, city, format, period, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 89: Get Overall MVP Leaderboard
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/leaderboards/mvp", "/leaderboards/mvp"})
    @Operation(summary = "API 89: Get Overall MVP Leaderboard", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<MvpLeaderboardResponse>> getMvpLeaderboard(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "scope", defaultValue = "city") String scope,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "period", defaultValue = "thisMonth") String period,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        MvpLeaderboardResponse response = leaderboardService.getMvpLeaderboard(currentUser, scope, city, period, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 90: Get Team Tournament Leaderboard
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/leaderboards/teams", "/leaderboards/teams"})
    @Operation(summary = "API 90: Get Team Tournament Leaderboard", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<TeamLeaderboardResponse>> getTeamLeaderboard(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "scope", defaultValue = "city") String scope,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "period", defaultValue = "thisYear") String period,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        TeamLeaderboardResponse response = leaderboardService.getTeamLeaderboard(currentUser, scope, city, period, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 91: Get Auction Price Leaderboard (Top Sold Players)
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/leaderboards/auction", "/leaderboards/auction"})
    @Operation(summary = "API 91: Get Auction Price Leaderboard", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<AuctionLeaderboardResponse>> getAuctionLeaderboard(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "scope", defaultValue = "city") String scope,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "period", defaultValue = "thisYear") String period,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        AuctionLeaderboardResponse response = leaderboardService.getAuctionLeaderboard(currentUser, scope, city, period, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
