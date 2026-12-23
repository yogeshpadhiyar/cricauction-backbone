package com.cricauction.modules.marketplace.service;

import com.cricauction.modules.marketplace.dto.request.CreateMarketplaceListingRequest;
import com.cricauction.modules.marketplace.dto.request.ReportMarketplaceListingRequest;
import com.cricauction.modules.marketplace.dto.response.*;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;

import java.math.BigDecimal;
import java.util.List;

public interface MarketplaceService {

    CreateMarketplaceListingResponse createListing(UserPrincipal currentUser, CreateMarketplaceListingRequest request);

    UploadMarketplacePhotosResponse uploadPhotos(UserPrincipal currentUser, String listingId, List<String> photoUrls);

    PagedDataResponse<MarketplaceItemResponse> searchListings(
            String category, String city, String condition, BigDecimal minPrice, BigDecimal maxPrice, int page, int limit);

    MarketplaceListingDetailResponse getListingDetail(String listingId);

    MarkSoldResponse markAsSold(UserPrincipal currentUser, String listingId);

    void deleteListing(UserPrincipal currentUser, String listingId);

    SaveListingResponse toggleSaveListing(UserPrincipal currentUser, String listingId);

    List<SavedMarketplaceItemResponse> getSavedListings(UserPrincipal currentUser);

    PagedDataResponse<MyMarketplaceItemResponse> getMyListings(UserPrincipal currentUser, String status, int page, int limit);

    void reportListing(UserPrincipal currentUser, String listingId, ReportMarketplaceListingRequest request);
}
