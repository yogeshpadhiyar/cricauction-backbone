package com.cricauction.modules.classifieds.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.classifieds.dto.request.*;
import com.cricauction.modules.classifieds.dto.response.*;
import com.cricauction.modules.classifieds.service.ClassifiedsService;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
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
@Tag(name = "Module 14: Community Classifieds — Looking For", description = "Endpoints for cricket classifieds board: players, teams, umpires, coaching, and location discovery")
public class ClassifiedsController {

    private final ClassifiedsService classifiedsService;

    /**
     * API 92: Create a Classifieds Post
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/classifieds", "/classifieds"})
    @Operation(summary = "API 92: Create a Classifieds Post", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<CreateClassifiedsPostResponse>> createPost(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody CreateClassifiedsPostRequest request) {
        CreateClassifiedsPostResponse response = classifiedsService.createPost(currentUser, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Classifieds post published", response));
    }

    /**
     * API 93: List Classifieds Posts (Community Feed)
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/classifieds", "/classifieds"})
    @Operation(summary = "API 93: List Classifieds Posts", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<ClassifiedsPostItemResponse>>> listPosts(
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "format", required = false) String format,
            @RequestParam(value = "playerRole", required = false) String playerRole,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        PagedDataResponse<ClassifiedsPostItemResponse> response = classifiedsService.listPosts(type, city, state, format, playerRole, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 94: Get Classifieds Post Detail
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/classifieds/{postId}", "/classifieds/{postId}"})
    @Operation(summary = "API 94: Get Classifieds Post Detail", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ClassifiedsPostDetailResponse>> getPostDetail(
            @PathVariable("postId") @NotBlank @Size(max = 100) String postId) {
        ClassifiedsPostDetailResponse response = classifiedsService.getPostDetail(postId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 95: Respond / Express Interest to a Classifieds Post
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/classifieds/{postId}/respond", "/classifieds/{postId}/respond"})
    @Operation(summary = "API 95: Respond / Express Interest", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<RespondClassifiedsResponse>> respondToPost(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("postId") @NotBlank @Size(max = 100) String postId,
            @Valid @RequestBody RespondClassifiedsRequest request) {
        RespondClassifiedsResponse response = classifiedsService.respondToPost(currentUser, postId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Your interest has been sent to the poster", response));
    }

    /**
     * API 96: List My Classifieds Posts
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/classifieds/my-posts", "/classifieds/my-posts"})
    @Operation(summary = "API 96: List My Classifieds Posts", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<ClassifiedsPostItemResponse>>> listMyPosts(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        PagedDataResponse<ClassifiedsPostItemResponse> response = classifiedsService.listMyPosts(currentUser, status, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 97: List Responses Received for My Post
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/classifieds/{postId}/responses", "/classifieds/{postId}/responses"})
    @Operation(summary = "API 97: List Responses Received for My Post", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ClassifiedsResponsesListResponse>> listResponses(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("postId") @NotBlank @Size(max = 100) String postId) {
        ClassifiedsResponsesListResponse response = classifiedsService.listResponses(currentUser, postId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 98: Update / Edit Classifieds Post
     */
    @PreAuthorize("isAuthenticated()")
    @PatchMapping({"/api/v1/classifieds/{postId}", "/classifieds/{postId}"})
    @Operation(summary = "API 98: Update / Edit Classifieds Post", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> updatePost(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("postId") @NotBlank @Size(max = 100) String postId,
            @Valid @RequestBody UpdateClassifiedsPostRequest request) {
        classifiedsService.updatePost(currentUser, postId, request);
        return ResponseEntity.ok(ApiResponse.success("Classifieds post updated", null));
    }

    /**
     * API 99: Close / Delete a Classifieds Post
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping({"/api/v1/classifieds/{postId}", "/classifieds/{postId}"})
    @Operation(summary = "API 99: Close / Delete Classifieds Post", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> closePost(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("postId") @NotBlank @Size(max = 100) String postId) {
        classifiedsService.closePost(currentUser, postId);
        return ResponseEntity.ok(ApiResponse.success("Classifieds post closed and removed", null));
    }

    /**
     * API 100: Report a Classifieds Post (Spam/Abuse)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/classifieds/{postId}/report", "/classifieds/{postId}/report"})
    @Operation(summary = "API 100: Report a Classifieds Post", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> reportPost(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("postId") @NotBlank @Size(max = 100) String postId,
            @Valid @RequestBody ReportClassifiedsRequest request) {
        classifiedsService.reportPost(currentUser, postId, request);
        return ResponseEntity.ok(ApiResponse.success("Report submitted. Our team will review it.", null));
    }

    /**
     * API 101: Get Classifieds Statistics (For Admin Dashboard)
     */
    @GetMapping({"/api/v1/admin/classifieds/stats", "/admin/classifieds/stats"})
    @Operation(summary = "API 101: Get Classifieds Statistics")
    public ResponseEntity<ApiResponse<ClassifiedsStatsResponse>> getAdminStats() {
        ClassifiedsStatsResponse response = classifiedsService.getAdminStats();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 102: Feature / Boost a Classifieds Post (Premium)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/classifieds/{postId}/boost", "/classifieds/{postId}/boost"})
    @Operation(summary = "API 102: Feature / Boost a Classifieds Post", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<BoostClassifiedsResponse>> boostPost(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("postId") @NotBlank @Size(max = 100) String postId,
            @Valid @RequestBody BoostClassifiedsRequest request) {
        BoostClassifiedsResponse response = classifiedsService.boostPost(currentUser, postId, request);
        return ResponseEntity.ok(ApiResponse.success("Post boosted", response));
    }

    /**
     * API 103: Get Nearby / Location-Based Classifieds
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/classifieds/nearby", "/classifieds/nearby"})
    @Operation(summary = "API 103: Get Nearby Classifieds", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<ClassifiedsPostItemResponse>>> getNearbyClassifieds(
            @RequestParam(value = "latitude", defaultValue = "21.1702") Double latitude,
            @RequestParam(value = "longitude", defaultValue = "72.8311") Double longitude,
            @RequestParam(value = "radiusKm", defaultValue = "30") Double radiusKm,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        PagedDataResponse<ClassifiedsPostItemResponse> response = classifiedsService.getNearbyClassifieds(latitude, longitude, radiusKm, type, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
