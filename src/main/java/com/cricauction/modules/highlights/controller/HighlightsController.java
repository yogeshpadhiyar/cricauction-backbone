package com.cricauction.modules.highlights.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.highlights.dto.request.GenerateHighlightRequest;
import com.cricauction.modules.highlights.dto.request.ShareHighlightRequest;
import com.cricauction.modules.highlights.dto.response.*;
import com.cricauction.modules.highlights.service.HighlightsService;
import com.cricauction.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Module 19: AI Highlights & Social Sharing", description = "Endpoints for generating AI match moments, performance share cards, tournament reels, and WhatsApp deep links")
public class HighlightsController {

    private final HighlightsService highlightsService;

    /**
     * API 134: Generate AI Highlight for a Match
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/matches/{matchId}/highlights/generate", "/matches/{matchId}/highlights/generate"})
    @Operation(summary = "API 134: Generate AI Highlight for a Match", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<GenerateHighlightJobResponse>> generateMatchHighlight(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("matchId") String matchId,
            @RequestBody(required = false) GenerateHighlightRequest request) {
        GenerateHighlightJobResponse response = highlightsService.generateMatchHighlight(currentUser, matchId, request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success("Highlight generation queued. Ready in ~2 minutes.", response));
    }

    /**
     * API 135: Get Generated Highlights for a Match
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/matches/{matchId}/highlights", "/matches/{matchId}/highlights"})
    @Operation(summary = "API 135: Get Generated Highlights for a Match", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<MatchHighlightsListResponse>> getMatchHighlights(
            @PathVariable("matchId") String matchId) {
        MatchHighlightsListResponse response = highlightsService.getMatchHighlights(matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 136: Share a Highlight (Generate Share URL)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/highlights/{highlightId}/share", "/highlights/{highlightId}/share"})
    @Operation(summary = "API 136: Share a Highlight", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ShareHighlightResponse>> shareHighlight(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("highlightId") String highlightId,
            @RequestBody(required = false) ShareHighlightRequest request) {
        ShareHighlightResponse response = highlightsService.shareHighlight(currentUser, highlightId, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 137: Get My Performance Share Card
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/players/{userId}/share-card/match/{matchId}", "/players/{userId}/share-card/match/{matchId}"})
    @Operation(summary = "API 137: Get My Performance Share Card", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PlayerShareCardResponse>> getPlayerShareCard(
            @PathVariable("userId") String userId,
            @PathVariable("matchId") String matchId) {
        PlayerShareCardResponse response = highlightsService.getPlayerShareCard(userId, matchId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 138: Get Tournament Highlights Reel
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/tournaments/{id}/highlights", "/tournaments/{id}/highlights"})
    @Operation(summary = "API 138: Get Tournament Highlights Reel", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<TournamentHighlightsResponse>> getTournamentHighlights(
            @PathVariable("id") String tournamentId) {
        TournamentHighlightsResponse response = highlightsService.getTournamentHighlights(tournamentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
