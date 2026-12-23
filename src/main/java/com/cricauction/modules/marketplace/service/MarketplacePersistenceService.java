package com.cricauction.modules.marketplace.service;

import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.marketplace.dto.request.CreateMarketplaceListingRequest;
import com.cricauction.modules.marketplace.dto.request.ReportMarketplaceListingRequest;
import com.cricauction.modules.marketplace.dto.response.CreateMarketplaceListingResponse;
import com.cricauction.modules.marketplace.dto.response.MarkSoldResponse;
import com.cricauction.modules.marketplace.dto.response.SaveListingResponse;
import com.cricauction.modules.marketplace.dto.response.UploadMarketplacePhotosResponse;
import com.cricauction.modules.marketplace.entity.MarketplaceListing;
import com.cricauction.modules.marketplace.entity.MarketplacePhoto;
import com.cricauction.modules.marketplace.entity.MarketplaceReport;
import com.cricauction.modules.marketplace.entity.MarketplaceSavedItem;
import com.cricauction.modules.marketplace.repository.MarketplaceListingRepository;
import com.cricauction.modules.marketplace.repository.MarketplacePhotoRepository;
import com.cricauction.modules.marketplace.repository.MarketplaceReportRepository;
import com.cricauction.modules.marketplace.repository.MarketplaceSavedItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketplacePersistenceService {

    private final MarketplaceListingRepository listingRepository;
    private final MarketplacePhotoRepository photoRepository;
    private final MarketplaceSavedItemRepository savedItemRepository;
    private final MarketplaceReportRepository reportRepository;
    private final JdbcTemplate jdbcTemplate;

    public void acquireMarketplaceAdvisoryLock(Long lockKey) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 19000000000L + Math.abs(lockKey)), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CreateMarketplaceListingResponse createListing(User seller, CreateMarketplaceListingRequest request) {
        acquireMarketplaceAdvisoryLock(seller.getId());

        String listingPublicId = "mkt_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);

        MarketplaceListing listing = MarketplaceListing.builder()
                .publicId(listingPublicId)
                .seller(seller)
                .category(request.getCategory().trim().toUpperCase())
                .title(request.getTitle().trim())
                .description(request.getDescription().trim())
                .brand(request.getBrand() != null ? request.getBrand().trim() : null)
                .condition(request.getCondition().trim().toUpperCase())
                .price(request.getPrice())
                .isNegotiable(request.getIsNegotiable() != null ? request.getIsNegotiable() : false)
                .city(request.getCity().trim())
                .state(request.getState() != null ? request.getState().trim() : "Gujarat")
                .contactPreference(request.getContactPreference() != null ? request.getContactPreference().trim() : "IN_APP")
                .status("ACTIVE")
                .viewsCount(0)
                .build();

        MarketplaceListing saved = listingRepository.save(listing);

        if (request.getPhotos() != null && !request.getPhotos().isEmpty()) {
            int order = 1;
            List<MarketplacePhoto> photos = new ArrayList<>();
            for (String url : request.getPhotos()) {
                if (url != null && !url.isBlank()) {
                    photos.add(MarketplacePhoto.builder()
                            .listing(saved)
                            .photoUrl(url.trim())
                            .displayOrder(order++)
                            .build());
                }
            }
            if (!photos.isEmpty()) {
                photoRepository.saveAll(photos);
            }
        }

        return CreateMarketplaceListingResponse.builder()
                .listingId(saved.getPublicId())
                .category(saved.getCategory())
                .status(saved.getStatus())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UploadMarketplacePhotosResponse uploadPhotos(User user, MarketplaceListing listing, List<String> photoUrls) {
        validateListingOwner(user, listing);
        acquireMarketplaceAdvisoryLock(listing.getId());

        List<MarketplacePhoto> existing = photoRepository.findByListingIdOrderByDisplayOrderAsc(listing.getId());
        int nextOrder = existing.size() + 1;

        List<MarketplacePhoto> newPhotos = new ArrayList<>();
        List<String> uploadedUrls = new ArrayList<>();
        for (String url : photoUrls) {
            if (url != null && !url.isBlank()) {
                String cleanUrl = url.trim();
                newPhotos.add(MarketplacePhoto.builder()
                        .listing(listing)
                        .photoUrl(cleanUrl)
                        .displayOrder(nextOrder++)
                        .build());
                uploadedUrls.add(cleanUrl);
            }
        }

        if (!newPhotos.isEmpty()) {
            photoRepository.saveAll(newPhotos);
        }

        return UploadMarketplacePhotosResponse.builder()
                .uploadedUrls(uploadedUrls)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public MarkSoldResponse markAsSold(User user, MarketplaceListing listing) {
        validateListingOwner(user, listing);
        acquireMarketplaceAdvisoryLock(listing.getId());

        listing.setStatus("SOLD");
        listingRepository.save(listing);

        return MarkSoldResponse.builder()
                .listingId(listing.getPublicId())
                .status("SOLD")
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteListing(User user, MarketplaceListing listing) {
        validateListingOwner(user, listing);
        acquireMarketplaceAdvisoryLock(listing.getId());

        listing.setStatus("DELETED");
        listingRepository.save(listing);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SaveListingResponse toggleSaveListing(User user, MarketplaceListing listing) {
        acquireMarketplaceAdvisoryLock(user.getId() * 1000000L + (listing.getId() % 1000000L));

        boolean alreadySaved = savedItemRepository.existsByUserIdAndListingId(user.getId(), listing.getId());
        if (alreadySaved) {
            savedItemRepository.deleteByUserAndListing(user.getId(), listing.getId());
            return SaveListingResponse.builder()
                    .listingId(listing.getPublicId())
                    .isSaved(false)
                    .build();
        } else {
            MarketplaceSavedItem item = MarketplaceSavedItem.builder()
                    .user(user)
                    .listing(listing)
                    .build();
            savedItemRepository.save(item);
            return SaveListingResponse.builder()
                    .listingId(listing.getPublicId())
                    .isSaved(true)
                    .build();
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void reportListing(User reporter, MarketplaceListing listing, ReportMarketplaceListingRequest request) {
        MarketplaceReport report = MarketplaceReport.builder()
                .listing(listing)
                .reporter(reporter)
                .reason(request.getReason().trim())
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .build();
        reportRepository.save(report);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void incrementViews(Long listingId) {
        listingRepository.incrementViewsCount(listingId);
    }

    private void validateListingOwner(User user, MarketplaceListing listing) {
        if (!listing.getSeller().getId().equals(user.getId())) {
            throw new ForbiddenException("FORBIDDEN", "Only the seller can modify or delete this marketplace listing.");
        }
    }
}
