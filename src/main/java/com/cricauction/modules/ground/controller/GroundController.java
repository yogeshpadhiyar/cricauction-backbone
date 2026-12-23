package com.cricauction.modules.ground.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.ground.dto.request.CreateGroundRequest;
import com.cricauction.modules.ground.dto.request.CreateGroundReviewRequest;
import com.cricauction.modules.ground.dto.request.UpdateGroundRequest;
import com.cricauction.modules.ground.dto.request.UploadGroundPhotosRequest;
import com.cricauction.modules.ground.dto.response.*;
import com.cricauction.modules.ground.service.GroundService;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Module 15: Ground & Venue Directory", description = "Endpoints for cricket ground listings, turf booking directories, ratings, reviews, and discovery")
public class GroundController {

    private final GroundService groundService;

    /**
     * API 104: Register / List a Ground (Ground Owner)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/grounds", "/grounds"})
    @Operation(summary = "API 104: Register / List a Ground", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<CreateGroundResponse>> registerGround(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody CreateGroundRequest request) {
        CreateGroundResponse response = groundService.registerGround(currentUser, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Ground listed successfully", response));
    }

    /**
     * API 105: Search Grounds & Venues
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/grounds", "/grounds"})
    @Operation(summary = "API 105: Search Grounds & Venues", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<GroundItemResponse>>> searchGrounds(
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "pitchType", required = false) String pitchType,
            @RequestParam(value = "format", required = false) String format,
            @RequestParam(value = "facilities", required = false) String facilities,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        PagedDataResponse<GroundItemResponse> response = groundService.searchGrounds(city, pitchType, format, facilities, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 106: Get Ground Details
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/grounds/{groundId}", "/grounds/{groundId}"})
    @Operation(summary = "API 106: Get Ground Details", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<GroundDetailResponse>> getGroundDetails(
            @PathVariable("groundId") String groundId) {
        GroundDetailResponse response = groundService.getGroundDetails(groundId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 107: Upload Ground Photos
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping(value = {"/api/v1/grounds/{groundId}/photos", "/grounds/{groundId}/photos"}, consumes = {"multipart/form-data"})
    @Operation(summary = "API 107: Upload Ground Photos (Multipart)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<UploadGroundPhotosResponse>> uploadPhotosMultipart(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("groundId") String groundId,
            @RequestParam(value = "photos", required = false) List<MultipartFile> files) {
        List<String> photoUrls = new ArrayList<>();
        if (files != null) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    String generatedUrl = "https://cdn.cricauction.app/grounds/" + groundId + "_" + UUID.randomUUID().toString().substring(0, 8) + ".jpg";
                    photoUrls.add(generatedUrl);
                }
            }
        }
        UploadGroundPhotosResponse response = groundService.uploadPhotos(currentUser, groundId, photoUrls);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 107 (JSON fallback): Upload Ground Photos (JSON URLs)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping(value = {"/api/v1/grounds/{groundId}/photos", "/grounds/{groundId}/photos"}, consumes = {"application/json"})
    @Operation(summary = "API 107: Upload Ground Photos (JSON Payload)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<UploadGroundPhotosResponse>> uploadPhotosJson(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("groundId") String groundId,
            @RequestBody UploadGroundPhotosRequest request) {
        List<String> photoUrls = request != null && request.getPhotoUrls() != null ? request.getPhotoUrls() : List.of();
        UploadGroundPhotosResponse response = groundService.uploadPhotos(currentUser, groundId, photoUrls);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 108: Rate & Review a Ground
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/grounds/{groundId}/reviews", "/grounds/{groundId}/reviews"})
    @Operation(summary = "API 108: Rate & Review a Ground", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<CreateGroundReviewResponse>> rateAndReviewGround(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("groundId") String groundId,
            @Valid @RequestBody CreateGroundReviewRequest request) {
        CreateGroundReviewResponse response = groundService.rateAndReviewGround(currentUser, groundId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Review submitted", response));
    }

    /**
     * API 109: Get Ground Reviews
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/grounds/{groundId}/reviews", "/grounds/{groundId}/reviews"})
    @Operation(summary = "API 109: Get Ground Reviews", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<GroundReviewsListResponse>> getGroundReviews(
            @PathVariable("groundId") String groundId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        GroundReviewsListResponse response = groundService.getGroundReviews(groundId, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 110: Update Ground Details (Ground Owner)
     */
    @PreAuthorize("isAuthenticated()")
    @PatchMapping({"/api/v1/grounds/{groundId}", "/grounds/{groundId}"})
    @Operation(summary = "API 110: Update Ground Details", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> updateGround(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("groundId") String groundId,
            @RequestBody UpdateGroundRequest request) {
        groundService.updateGround(currentUser, groundId, request);
        return ResponseEntity.ok(ApiResponse.message("Ground details updated"));
    }
}
