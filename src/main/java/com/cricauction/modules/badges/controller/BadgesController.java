package com.cricauction.modules.badges.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.badges.dto.request.*;
import com.cricauction.modules.badges.dto.response.*;
import com.cricauction.modules.badges.service.BadgesService;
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

import java.util.List;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Module 12: Badges & Awards System", description = "Endpoints for badge catalog, user badges, profile showcase, automatic evaluation, and awards")
public class BadgesController {

    private final BadgesService badgesService;

    /**
     * API 81: List All Available Badges
     */
    @GetMapping({"/api/v1/badges", "/badges"})
    @Operation(summary = "API 81: List All Available Badges")
    public ResponseEntity<ApiResponse<List<BadgeDto>>> listBadges(
            @RequestParam(value = "category", required = false) String category) {
        List<BadgeDto> response = badgesService.listBadges(category);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 82: Get My Earned Badges
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/users/badges", "/users/badges"})
    @Operation(summary = "API 82: Get My Earned Badges", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<UserBadgesResponse>> getMyBadges(
            @AuthenticationPrincipal UserPrincipal currentUser) {
        UserBadgesResponse response = badgesService.getMyBadges(currentUser);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 83: Get Another User's Badges
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/users/{userId}/badges", "/users/{userId}/badges"})
    @Operation(summary = "API 83: Get Another User's Badges", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<UserBadgesResponse>> getUserBadges(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("userId") @NotBlank @Size(max = 100) String userId) {
        UserBadgesResponse response = badgesService.getUserBadges(currentUser, userId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 84: Set Badge Showcase (Pin Badges to Profile)
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping({"/api/v1/users/badges/showcase", "/users/badges/showcase"})
    @Operation(summary = "API 84: Set Badge Showcase", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ShowcaseUpdateResponse>> setShowcase(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody SetBadgeShowcaseRequest request) {
        ShowcaseUpdateResponse response = badgesService.setShowcase(currentUser, request);
        return ResponseEntity.ok(ApiResponse.success("Badge showcase updated", response));
    }

    /**
     * API 85: Trigger Badge Evaluation (Internal / Event-Driven)
     */
    @PostMapping({"/api/v1/internal/badges/evaluate", "/internal/badges/evaluate"})
    @Operation(summary = "API 85: Trigger Badge Evaluation")
    public ResponseEntity<ApiResponse<EvaluateBadgeResponse>> evaluateAndAward(
            @Valid @RequestBody EvaluateBadgeRequest request) {
        EvaluateBadgeResponse response = badgesService.evaluateAndAward(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 86: Get Awards (Leaderboard-Based Recognition)
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/awards", "/awards"})
    @Operation(summary = "API 86: Get Awards", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<AwardsResponse>> getAwards(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "period", defaultValue = "monthly") String period,
            @RequestParam(value = "scope", defaultValue = "city") String scope,
            @RequestParam(value = "city", required = false) String city) {
        AwardsResponse response = badgesService.getAwards(currentUser, period, scope, city);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
