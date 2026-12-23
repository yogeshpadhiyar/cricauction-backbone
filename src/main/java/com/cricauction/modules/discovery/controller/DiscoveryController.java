package com.cricauction.modules.discovery.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.discovery.dto.response.*;
import com.cricauction.modules.discovery.service.DiscoveryService;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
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

import java.util.List;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Module 21: Search & Player Discovery", description = "Endpoints for global platform search, nearby player discovery, trending tournaments, and community statistics")
public class DiscoveryController {

    private final DiscoveryService discoveryService;

    /**
     * API 139: Global Search
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/search", "/search"})
    @Operation(summary = "API 139: Global Search", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<GlobalSearchResponse>> globalSearch(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "q", required = false) String query,
            @RequestParam(value = "type", defaultValue = "all") String type,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        GlobalSearchResponse response = discoveryService.globalSearch(currentUser, query, type, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 140: Search Players with Filters
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/search/players", "/search/players"})
    @Operation(summary = "API 140: Search Players with Filters", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<PlayerSearchResultResponse>>> searchPlayers(
            @RequestParam(value = "q", required = false) String query,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "playingRole", required = false) String playingRole,
            @RequestParam(value = "battingStyle", required = false) String battingStyle,
            @RequestParam(value = "bowlingStyle", required = false) String bowlingStyle,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        PagedDataResponse<PlayerSearchResultResponse> response = discoveryService.searchPlayers(
                query, city, state, playingRole, battingStyle, bowlingStyle, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 141: Search Tournaments (Discover)
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/search/tournaments", "/search/tournaments"})
    @Operation(summary = "API 141: Search Tournaments (Discover)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<TournamentSearchResultResponse>>> searchTournaments(
            @RequestParam(value = "q", required = false) String query,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "format", required = false) String format,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        PagedDataResponse<TournamentSearchResultResponse> response = discoveryService.searchTournaments(
                query, city, state, format, status, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 142: Search Teams
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/search/teams", "/search/teams"})
    @Operation(summary = "API 142: Search Teams", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<TeamSearchResultResponse>>> searchTeams(
            @RequestParam(value = "q", required = false) String query,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        PagedDataResponse<TeamSearchResultResponse> response = discoveryService.searchTeams(query, city, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 143: Discover Nearby Players (Location-Based)
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/discover/players/nearby", "/discover/players/nearby"})
    @Operation(summary = "API 143: Discover Nearby Players", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<NearbyPlayerResponse>>> discoverNearbyPlayers(
            @RequestParam(value = "latitude", required = false) Double latitude,
            @RequestParam(value = "longitude", required = false) Double longitude,
            @RequestParam(value = "radiusKm", defaultValue = "20") Double radiusKm,
            @RequestParam(value = "playingRole", required = false) String playingRole,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        PagedDataResponse<NearbyPlayerResponse> response = discoveryService.discoverNearbyPlayers(
                latitude, longitude, radiusKm, playingRole, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 144: Discover Trending Tournaments
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/discover/tournaments/trending", "/discover/tournaments/trending"})
    @Operation(summary = "API 144: Discover Trending Tournaments", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<List<TrendingTournamentResponse>>> getTrendingTournaments(
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "limit", defaultValue = "5") int limit) {
        List<TrendingTournamentResponse> response = discoveryService.getTrendingTournaments(city, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 145: Discover Suggested Players to Follow
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/discover/players/suggested", "/discover/players/suggested"})
    @Operation(summary = "API 145: Discover Suggested Players to Follow", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<List<SuggestedPlayerResponse>>> getSuggestedPlayers(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        List<SuggestedPlayerResponse> response = discoveryService.getSuggestedPlayers(currentUser, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 146: Get Trending Players (City Spotlight)
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/discover/players/trending", "/discover/players/trending"})
    @Operation(summary = "API 146: Get Trending Players", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<List<TrendingPlayerResponse>>> getTrendingPlayers(
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        List<TrendingPlayerResponse> response = discoveryService.getTrendingPlayers(city, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 147: Get Community Stats (Public)
     */
    @GetMapping({"/api/v1/community/stats", "/community/stats"})
    @Operation(summary = "API 147: Get Community Stats (Public)")
    public ResponseEntity<ApiResponse<CommunityStatsResponse>> getCommunityStats() {
        CommunityStatsResponse response = discoveryService.getCommunityStats();
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
