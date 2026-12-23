package com.cricauction.modules.marketplace.service.impl;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.marketplace.dto.request.CreateMarketplaceListingRequest;
import com.cricauction.modules.marketplace.dto.request.ReportMarketplaceListingRequest;
import com.cricauction.modules.marketplace.dto.response.*;
import com.cricauction.modules.marketplace.entity.MarketplaceListing;
import com.cricauction.modules.marketplace.service.MarketplacePersistenceService;
import com.cricauction.modules.marketplace.service.MarketplaceQueryService;
import com.cricauction.modules.marketplace.service.MarketplaceService;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketplaceServiceImpl implements MarketplaceService {

    private final MarketplaceQueryService queryService;
    private final MarketplacePersistenceService persistenceService;

    @Override
    public CreateMarketplaceListingResponse createListing(UserPrincipal currentUser, CreateMarketplaceListingRequest request) {
        User seller = queryService.findUser(String.valueOf(currentUser.getId()));
        CreateMarketplaceListingResponse response = persistenceService.createListing(seller, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public UploadMarketplacePhotosResponse uploadPhotos(UserPrincipal currentUser, String listingId, List<String> photoUrls) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        MarketplaceListing listing = queryService.findListing(listingId);
        UploadMarketplacePhotosResponse response = persistenceService.uploadPhotos(user, listing, photoUrls);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public PagedDataResponse<MarketplaceItemResponse> searchListings(
            String category, String city, String condition, BigDecimal minPrice, BigDecimal maxPrice, int page, int limit) {
        return queryService.searchListings(category, city, condition, minPrice, maxPrice, page, limit);
    }

    @Override
    public MarketplaceListingDetailResponse getListingDetail(String listingId) {
        MarketplaceListing listing = queryService.findListing(listingId);
        persistenceService.incrementViews(listing.getId());
        return queryService.getListingDetail(listingId);
    }

    @Override
    public MarkSoldResponse markAsSold(UserPrincipal currentUser, String listingId) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        MarketplaceListing listing = queryService.findListing(listingId);
        MarkSoldResponse response = persistenceService.markAsSold(user, listing);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public void deleteListing(UserPrincipal currentUser, String listingId) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        MarketplaceListing listing = queryService.findListing(listingId);
        persistenceService.deleteListing(user, listing);
        queryService.invalidateCache();
    }

    @Override
    public SaveListingResponse toggleSaveListing(UserPrincipal currentUser, String listingId) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        MarketplaceListing listing = queryService.findListing(listingId);
        SaveListingResponse response = persistenceService.toggleSaveListing(user, listing);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public List<SavedMarketplaceItemResponse> getSavedListings(UserPrincipal currentUser) {
        return queryService.getSavedListings(currentUser.getId());
    }

    @Override
    public PagedDataResponse<MyMarketplaceItemResponse> getMyListings(UserPrincipal currentUser, String status, int page, int limit) {
        return queryService.getMyListings(currentUser.getId(), status, page, limit);
    }

    @Override
    public void reportListing(UserPrincipal currentUser, String listingId, ReportMarketplaceListingRequest request) {
        User reporter = queryService.findUser(String.valueOf(currentUser.getId()));
        MarketplaceListing listing = queryService.findListing(listingId);
        persistenceService.reportListing(reporter, listing, request);
    }
}
