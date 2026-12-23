package com.cricauction.modules.social.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.social.dto.request.*;
import com.cricauction.modules.social.dto.response.*;
import com.cricauction.modules.social.service.SocialService;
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
@Tag(name = "Module 10: Social Follow System & Activity Feed", description = "Endpoints for following users, activity feed, cheers, comments, and public cricket profiles")
public class SocialController {

    private final SocialService socialService;

    /**
     * API 63: Follow a User
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/social/follow", "/social/follow"})
    @Operation(summary = "API 63: Follow a User", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<FollowActionResponse>> followUser(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody FollowUserRequest request) {
        FollowActionResponse response = socialService.followUser(currentUser, request);
        return ResponseEntity.ok(ApiResponse.success("You are now following " + response.getFollowedUserName(), response));
    }

    /**
     * API 64: Unfollow a User
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping({"/api/v1/social/follow/{targetUserId}", "/social/follow/{targetUserId}"})
    @Operation(summary = "API 64: Unfollow a User", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<FollowActionResponse>> unfollowUser(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("targetUserId") @NotBlank @Size(max = 100) String targetUserId) {
        FollowActionResponse response = socialService.unfollowUser(currentUser, targetUserId);
        return ResponseEntity.ok(ApiResponse.success("Unfollowed successfully", response));
    }

    /**
     * API 65: Get My Followers List
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/social/followers", "/social/followers"})
    @Operation(summary = "API 65: Get My Followers List", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<FollowerItemResponse>>> getFollowers(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit,
            @RequestParam(value = "search", required = false) String search) {
        PagedDataResponse<FollowerItemResponse> response = socialService.getFollowers(currentUser, page, limit, search);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 66: Get My Following List
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/social/following", "/social/following"})
    @Operation(summary = "API 66: Get My Following List", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<FollowingItemResponse>>> getFollowing(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit,
            @RequestParam(value = "search", required = false) String search) {
        PagedDataResponse<FollowingItemResponse> response = socialService.getFollowing(currentUser, page, limit, search);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 67: Get Activity Feed (Home Feed)
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/feed", "/feed"})
    @Operation(summary = "API 67: Get Activity Feed", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<ActivityFeedItemResponse>>> getActivityFeed(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit,
            @RequestParam(value = "type", defaultValue = "all") String type) {
        PagedDataResponse<ActivityFeedItemResponse> response = socialService.getActivityFeed(currentUser, page, limit, type);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 68: Cheer a Feed Post
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/feed/{feedId}/cheer", "/feed/{feedId}/cheer"})
    @Operation(summary = "API 68: Cheer a Feed Post", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<CheerActionResponse>> cheerFeed(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("feedId") @NotBlank @Size(max = 100) String feedId) {
        CheerActionResponse response = socialService.cheerFeed(currentUser, feedId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 69: Uncheer a Feed Post
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping({"/api/v1/feed/{feedId}/cheer", "/feed/{feedId}/cheer"})
    @Operation(summary = "API 69: Uncheer a Feed Post", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<CheerActionResponse>> uncheerFeed(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("feedId") @NotBlank @Size(max = 100) String feedId) {
        CheerActionResponse response = socialService.uncheerFeed(currentUser, feedId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 70: Add Comment on Feed Post
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/feed/{feedId}/comments", "/feed/{feedId}/comments"})
    @Operation(summary = "API 70: Add Comment on Feed Post", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<FeedCommentResponse>> addComment(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("feedId") @NotBlank @Size(max = 100) String feedId,
            @Valid @RequestBody AddCommentRequest request) {
        FeedCommentResponse response = socialService.addComment(currentUser, feedId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Comment posted", response));
    }

    /**
     * API 71: List Comments on Feed Post
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/feed/{feedId}/comments", "/feed/{feedId}/comments"})
    @Operation(summary = "API 71: List Comments on Feed Post", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<FeedCommentResponse>>> getComments(
            @PathVariable("feedId") @NotBlank @Size(max = 100) String feedId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        PagedDataResponse<FeedCommentResponse> response = socialService.getComments(feedId, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 72: Get a User's Public Profile & Social Summary
     */
    @GetMapping({"/api/v1/users/{userId}/public-profile", "/users/{userId}/public-profile"})
    @Operation(summary = "API 72: Get a User's Public Profile & Social Summary")
    public ResponseEntity<ApiResponse<PublicProfileResponse>> getPublicProfile(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("userId") @NotBlank @Size(max = 100) String userId) {
        PublicProfileResponse response = socialService.getPublicProfile(currentUser, userId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
