package com.cricauction.modules.careerstats.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.careerstats.dto.response.*;
import com.cricauction.modules.careerstats.service.CareerStatsService;
import com.cricauction.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Module 11: Player Career Stats & CricInsights Analytics", description = "Endpoints for career batting, bowling, fielding, MVP rankings, insights, and milestone share cards")
public class CareerStatsController {

    private final CareerStatsService careerStatsService;

    /**
     * API 73: Get Player Career Batting Statistics
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/players/{userId}/stats/batting", "/players/{userId}/stats/batting"})
    @Operation(summary = "API 73: Get Player Career Batting Statistics", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PlayerBattingStatsResponse>> getBattingStats(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("userId") @NotBlank @Size(max = 100) String userId,
            @RequestParam(value = "period", defaultValue = "all") String period,
            @RequestParam(value = "format", defaultValue = "T20") String format) {
        PlayerBattingStatsResponse response = careerStatsService.getBattingStats(currentUser, userId, period, format);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 74: Get Player Career Bowling Statistics
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/players/{userId}/stats/bowling", "/players/{userId}/stats/bowling"})
    @Operation(summary = "API 74: Get Player Career Bowling Statistics", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PlayerBowlingStatsResponse>> getBowlingStats(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("userId") @NotBlank @Size(max = 100) String userId,
            @RequestParam(value = "period", defaultValue = "all") String period,
            @RequestParam(value = "format", defaultValue = "T20") String format) {
        PlayerBowlingStatsResponse response = careerStatsService.getBowlingStats(currentUser, userId, period, format);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 75: Get Player Career Fielding Statistics
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/players/{userId}/stats/fielding", "/players/{userId}/stats/fielding"})
    @Operation(summary = "API 75: Get Player Career Fielding Statistics", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PlayerFieldingStatsResponse>> getFieldingStats(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("userId") @NotBlank @Size(max = 100) String userId) {
        PlayerFieldingStatsResponse response = careerStatsService.getFieldingStats(currentUser, userId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 76: Get Player MVP Points & Ranking
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/players/{userId}/mvp", "/players/{userId}/mvp"})
    @Operation(summary = "API 76: Get Player MVP Points & Ranking", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PlayerMvpResponse>> getMvpStats(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("userId") @NotBlank @Size(max = 100) String userId,
            @RequestParam(value = "scope", defaultValue = "city") String scope,
            @RequestParam(value = "city", required = false) String city) {
        PlayerMvpResponse response = careerStatsService.getMvpStats(currentUser, userId, scope, city);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 77: Get Player Match-by-Match Performance History
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/players/{userId}/stats/match-history", "/players/{userId}/stats/match-history"})
    @Operation(summary = "API 77: Get Player Match-by-Match Performance History", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PlayerMatchHistoryResponse>> getMatchHistory(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("userId") @NotBlank @Size(max = 100) String userId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "10") int limit,
            @RequestParam(value = "format", defaultValue = "T20") String format) {
        PlayerMatchHistoryResponse response = careerStatsService.getMatchHistory(currentUser, userId, page, limit, format);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 78: Get Player CricInsights — Form & Trend Analysis
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/players/{userId}/insights", "/players/{userId}/insights"})
    @Operation(summary = "API 78: Get Player CricInsights", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PlayerInsightsResponse>> getPlayerInsights(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("userId") @NotBlank @Size(max = 100) String userId,
            @RequestParam(value = "period", defaultValue = "last10matches") String period) {
        PlayerInsightsResponse response = careerStatsService.getPlayerInsights(currentUser, userId, period);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 79: Get Player's Tournament Participation History
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/players/{userId}/tournaments", "/players/{userId}/tournaments"})
    @Operation(summary = "API 79: Get Player's Tournament Participation History", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PlayerTournamentsResponse>> getPlayerTournaments(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("userId") @NotBlank @Size(max = 100) String userId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        PlayerTournamentsResponse response = careerStatsService.getPlayerTournaments(currentUser, userId, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 80: Get Scorecard Sharing Card (Milestone Graphic)
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/players/{userId}/share-card", "/players/{userId}/share-card"})
    @Operation(summary = "API 80: Get Scorecard Sharing Card", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ShareCardResponse>> getShareCard(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("userId") @NotBlank @Size(max = 100) String userId,
            @RequestParam(value = "matchId", defaultValue = "match_01") String matchId) {
        ShareCardResponse response = careerStatsService.getShareCard(currentUser, userId, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
