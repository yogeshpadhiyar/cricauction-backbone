package com.cricauction.modules.marketplace.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.auth.repository.UserRepository;
import com.cricauction.modules.marketplace.dto.response.*;
import com.cricauction.modules.marketplace.entity.MarketplaceListing;
import com.cricauction.modules.marketplace.entity.MarketplacePhoto;
import com.cricauction.modules.marketplace.entity.MarketplaceSavedItem;
import com.cricauction.modules.marketplace.repository.MarketplaceListingRepository;
import com.cricauction.modules.marketplace.repository.MarketplacePhotoRepository;
import com.cricauction.modules.marketplace.repository.MarketplaceSavedItemRepository;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MarketplaceQueryService {

    private final MarketplaceListingRepository listingRepository;
    private final MarketplacePhotoRepository photoRepository;
    private final MarketplaceSavedItemRepository savedItemRepository;
    private final UserRepository userRepository;

    private final BoundedLruCache<String, Object> marketplaceCache = new BoundedLruCache<>(500, 5);

    public void invalidateCache() {
        marketplaceCache.clear();
    }

    public User findUser(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_USER_ID", "User identifier cannot be empty.");
        }
        String clean = identifier.trim().replaceFirst("^(?i)(usr_)", "");
        if (clean.matches("^\\d+$")) {
            return userRepository.findById(Long.parseLong(clean))
                    .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found: " + identifier));
        }
        return userRepository.findByEmail(identifier.trim())
                .or(() -> userRepository.findByMobile(identifier.trim()))
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found: " + identifier));
    }

    public MarketplaceListing findListing(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_LISTING_ID", "Marketplace listing identifier cannot be empty.");
        }
        return listingRepository.findByIdentifier(identifier.trim())
                .orElseThrow(() -> new ResourceNotFoundException("LISTING_NOT_FOUND", "Listing not found: " + identifier));
    }

    @SuppressWarnings("unchecked")
    public PagedDataResponse<MarketplaceItemResponse> searchListings(
            String category, String city, String condition, BigDecimal minPrice, BigDecimal maxPrice, int page, int limit) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = (limit <= 0 || limit > 100) ? 20 : limit;

        String cacheKey = "search:" + category + ":" + city + ":" + condition + ":" + minPrice + ":" + maxPrice + ":" + page + ":" + limit;
        Object cached = marketplaceCache.get(cacheKey);
        if (cached instanceof PagedDataResponse) {
            return (PagedDataResponse<MarketplaceItemResponse>) cached;
        }

        PageRequest pageRequest = PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.DESC, "created_at"));
        Page<MarketplaceListing> listingPage = listingRepository.searchListings(
                (category != null && !category.isBlank()) ? category.trim() : null,
                (city != null && !city.isBlank()) ? city.trim() : null,
                (condition != null && !condition.isBlank()) ? condition.trim() : null,
                minPrice,
                maxPrice,
                pageRequest
        );

        List<MarketplaceItemResponse> items = listingPage.getContent().stream().map(l -> {
            List<MarketplacePhoto> photos = photoRepository.findByListingIdOrderByDisplayOrderAsc(l.getId());
            String thumb = !photos.isEmpty() ? photos.getFirst().getPhotoUrl() : null;

            return MarketplaceItemResponse.builder()
                    .listingId(l.getPublicId())
                    .category(l.getCategory())
                    .title(l.getTitle())
                    .condition(l.getCondition())
                    .price(l.getPrice())
                    .isNegotiable(l.getIsNegotiable())
                    .city(l.getCity())
                    .thumbnail(thumb)
                    .seller(MarketplaceItemResponse.SellerDto.builder()
                            .userId("usr_" + l.getSeller().getId())
                            .name(l.getSeller().getFullName())
                            .photo(l.getSeller().getProfilePhotoUrl())
                            .build())
                    .postedAt(l.getCreatedAt())
                    .build();
        }).collect(Collectors.toList());

        PagedDataResponse.PaginationDto pagination = PagedDataResponse.PaginationDto.builder()
                .page(page)
                .limit(pageSize)
                .total(listingPage.getTotalElements())
                .totalPages(listingPage.getTotalPages())
                .hasNext(listingPage.hasNext())
                .build();

        PagedDataResponse<MarketplaceItemResponse> result = PagedDataResponse.<MarketplaceItemResponse>builder()
                .items(items)
                .pagination(pagination)
                .build();

        marketplaceCache.put(cacheKey, result);
        return result;
    }

    public MarketplaceListingDetailResponse getListingDetail(String listingId) {
        String cacheKey = "detail:" + listingId;
        Object cached = marketplaceCache.get(cacheKey);
        if (cached instanceof MarketplaceListingDetailResponse detailRes) {
            return detailRes;
        }

        MarketplaceListing listing = findListing(listingId);
        List<String> photos = photoRepository.findByListingIdOrderByDisplayOrderAsc(listing.getId()).stream()
                .map(MarketplacePhoto::getPhotoUrl)
                .collect(Collectors.toList());

        long sellerCount = listingRepository.countBySellerIdAndStatus(listing.getSeller().getId(), "ACTIVE");

        MarketplaceListingDetailResponse response = MarketplaceListingDetailResponse.builder()
                .listingId(listing.getPublicId())
                .category(listing.getCategory())
                .title(listing.getTitle())
                .description(listing.getDescription())
                .brand(listing.getBrand())
                .condition(listing.getCondition())
                .price(listing.getPrice())
                .isNegotiable(listing.getIsNegotiable())
                .city(listing.getCity())
                .state(listing.getState())
                .photos(photos)
                .seller(MarketplaceListingDetailResponse.DetailSellerDto.builder()
                        .userId("usr_" + listing.getSeller().getId())
                        .name(listing.getSeller().getFullName())
                        .photo(listing.getSeller().getProfilePhotoUrl())
                        .city(listing.getSeller().getCity())
                        .listingsCount(sellerCount)
                        .build())
                .viewsCount(listing.getViewsCount())
                .status(listing.getStatus())
                .postedAt(listing.getCreatedAt())
                .build();

        marketplaceCache.put(cacheKey, response);
        return response;
    }

    public List<SavedMarketplaceItemResponse> getSavedListings(Long userId) {
        List<MarketplaceSavedItem> saved = savedItemRepository.findByUserIdWithListing(userId);
        return saved.stream().map(s -> {
            MarketplaceListing l = s.getListing();
            List<MarketplacePhoto> photos = photoRepository.findByListingIdOrderByDisplayOrderAsc(l.getId());
            String thumb = !photos.isEmpty() ? photos.getFirst().getPhotoUrl() : null;

            return SavedMarketplaceItemResponse.builder()
                    .listingId(l.getPublicId())
                    .title(l.getTitle())
                    .price(l.getPrice())
                    .condition(l.getCondition())
                    .thumbnail(thumb)
                    .status(l.getStatus())
                    .build();
        }).collect(Collectors.toList());
    }

    public PagedDataResponse<MyMarketplaceItemResponse> getMyListings(Long sellerId, String status, int page, int limit) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = (limit <= 0 || limit > 100) ? 10 : limit;

        PageRequest pageRequest = PageRequest.of(pageIndex, pageSize);
        Page<MarketplaceListing> listingPage;
        if (status != null && !status.isBlank()) {
            listingPage = listingRepository.findBySellerIdAndStatusOrderByCreatedAtDesc(sellerId, status.trim().toUpperCase(), pageRequest);
        } else {
            listingPage = listingRepository.findBySellerIdOrderByCreatedAtDesc(sellerId, pageRequest);
        }

        List<MyMarketplaceItemResponse> items = listingPage.getContent().stream().map(l ->
                MyMarketplaceItemResponse.builder()
                        .listingId(l.getPublicId())
                        .title(l.getTitle())
                        .price(l.getPrice())
                        .status(l.getStatus())
                        .viewsCount(l.getViewsCount())
                        .postedAt(l.getCreatedAt())
                        .build()
        ).collect(Collectors.toList());

        PagedDataResponse.PaginationDto pagination = PagedDataResponse.PaginationDto.builder()
                .page(page)
                .limit(pageSize)
                .total(listingPage.getTotalElements())
                .totalPages(listingPage.getTotalPages())
                .hasNext(listingPage.hasNext())
                .build();

        return PagedDataResponse.<MyMarketplaceItemResponse>builder()
                .items(items)
                .pagination(pagination)
                .build();
    }
}
