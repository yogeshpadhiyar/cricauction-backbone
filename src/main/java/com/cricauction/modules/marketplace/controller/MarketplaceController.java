package com.cricauction.modules.marketplace.controller;

import com.cricauction.common.api.ApiResponse;
import com.cricauction.modules.marketplace.dto.request.CreateMarketplaceListingRequest;
import com.cricauction.modules.marketplace.dto.request.ReportMarketplaceListingRequest;
import com.cricauction.modules.marketplace.dto.request.UploadMarketplacePhotosRequest;
import com.cricauction.modules.marketplace.dto.response.*;
import com.cricauction.modules.marketplace.service.MarketplaceService;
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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@Tag(name = "Module 17: Cricket Gear Marketplace", description = "Endpoints for buying and selling cricket equipment, gear, wishlist, and verified listings")
public class MarketplaceController {

    private final MarketplaceService marketplaceService;

    /**
     * API 119: Create a Marketplace Listing
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/marketplace/listings", "/marketplace/listings"})
    @Operation(summary = "API 119: Create a Marketplace Listing", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<CreateMarketplaceListingResponse>> createListing(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody CreateMarketplaceListingRequest request) {
        CreateMarketplaceListingResponse response = marketplaceService.createListing(currentUser, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Listing published", response));
    }

    /**
     * API 120: Upload Listing Photos (Multipart)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping(value = {"/api/v1/marketplace/listings/{listingId}/photos", "/marketplace/listings/{listingId}/photos"}, consumes = {"multipart/form-data"})
    @Operation(summary = "API 120: Upload Listing Photos (Multipart)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<UploadMarketplacePhotosResponse>> uploadPhotosMultipart(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("listingId") String listingId,
            @RequestParam(value = "photos", required = false) List<MultipartFile> files) {
        List<String> photoUrls = new ArrayList<>();
        if (files != null) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    String generatedUrl = "https://cdn.cricauction.app/marketplace/" + listingId + "_" + UUID.randomUUID().toString().substring(0, 8) + ".jpg";
                    photoUrls.add(generatedUrl);
                }
            }
        }
        UploadMarketplacePhotosResponse response = marketplaceService.uploadPhotos(currentUser, listingId, photoUrls);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 120 (JSON fallback): Upload Listing Photos (JSON Payload)
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping(value = {"/api/v1/marketplace/listings/{listingId}/photos", "/marketplace/listings/{listingId}/photos"}, consumes = {"application/json"})
    @Operation(summary = "API 120: Upload Listing Photos (JSON Payload)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<UploadMarketplacePhotosResponse>> uploadPhotosJson(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("listingId") String listingId,
            @RequestBody UploadMarketplacePhotosRequest request) {
        List<String> photoUrls = request != null && request.getPhotoUrls() != null ? request.getPhotoUrls() : List.of();
        UploadMarketplacePhotosResponse response = marketplaceService.uploadPhotos(currentUser, listingId, photoUrls);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 121: List Marketplace Items
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/marketplace/listings", "/marketplace/listings"})
    @Operation(summary = "API 121: List Marketplace Items", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<MarketplaceItemResponse>>> searchListings(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "condition", required = false) String condition,
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        PagedDataResponse<MarketplaceItemResponse> response = marketplaceService.searchListings(
                category, city, condition, minPrice, maxPrice, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 122: Get Marketplace Listing Detail
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/marketplace/listings/{listingId}", "/marketplace/listings/{listingId}"})
    @Operation(summary = "API 122: Get Marketplace Listing Detail", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<MarketplaceListingDetailResponse>> getListingDetail(
            @PathVariable("listingId") String listingId) {
        MarketplaceListingDetailResponse response = marketplaceService.getListingDetail(listingId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 123: Mark Listing as Sold
     */
    @PreAuthorize("isAuthenticated()")
    @PatchMapping({"/api/v1/marketplace/listings/{listingId}/sold", "/marketplace/listings/{listingId}/sold"})
    @Operation(summary = "API 123: Mark Listing as Sold", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<MarkSoldResponse>> markAsSold(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("listingId") String listingId) {
        MarkSoldResponse response = marketplaceService.markAsSold(currentUser, listingId);
        return ResponseEntity.ok(ApiResponse.success("Listing marked as SOLD", response));
    }

    /**
     * API 124: Delete Marketplace Listing
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping({"/api/v1/marketplace/listings/{listingId}", "/marketplace/listings/{listingId}"})
    @Operation(summary = "API 124: Delete Marketplace Listing", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> deleteListing(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("listingId") String listingId) {
        marketplaceService.deleteListing(currentUser, listingId);
        return ResponseEntity.ok(ApiResponse.message("Listing removed"));
    }

    /**
     * API 125: Save / Wishlist a Listing
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/marketplace/listings/{listingId}/save", "/marketplace/listings/{listingId}/save"})
    @Operation(summary = "API 125: Save / Wishlist a Listing", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<SaveListingResponse>> toggleSaveListing(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("listingId") String listingId) {
        SaveListingResponse response = marketplaceService.toggleSaveListing(currentUser, listingId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 126: Get My Saved Marketplace Listings
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/marketplace/saved", "/marketplace/saved"})
    @Operation(summary = "API 126: Get My Saved Marketplace Listings", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<List<SavedMarketplaceItemResponse>>> getSavedListings(
            @AuthenticationPrincipal UserPrincipal currentUser) {
        List<SavedMarketplaceItemResponse> response = marketplaceService.getSavedListings(currentUser);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 127: Get My Marketplace Listings
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping({"/api/v1/marketplace/my-listings", "/marketplace/my-listings"})
    @Operation(summary = "API 127: Get My Marketplace Listings", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<PagedDataResponse<MyMarketplaceItemResponse>>> getMyListings(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        PagedDataResponse<MyMarketplaceItemResponse> response = marketplaceService.getMyListings(currentUser, status, page, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * API 128: Report a Marketplace Listing
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping({"/api/v1/marketplace/listings/{listingId}/report", "/marketplace/listings/{listingId}/report"})
    @Operation(summary = "API 128: Report a Marketplace Listing", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> reportListing(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable("listingId") String listingId,
            @Valid @RequestBody ReportMarketplaceListingRequest request) {
        marketplaceService.reportListing(currentUser, listingId, request);
        return ResponseEntity.ok(ApiResponse.message("Report submitted. Our team will review it."));
    }
}
