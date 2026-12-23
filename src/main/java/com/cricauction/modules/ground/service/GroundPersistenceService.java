package com.cricauction.modules.ground.service;

import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.ground.dto.request.CreateGroundRequest;
import com.cricauction.modules.ground.dto.request.CreateGroundReviewRequest;
import com.cricauction.modules.ground.dto.request.UpdateGroundRequest;
import com.cricauction.modules.ground.dto.response.CreateGroundResponse;
import com.cricauction.modules.ground.dto.response.CreateGroundReviewResponse;
import com.cricauction.modules.ground.dto.response.UploadGroundPhotosResponse;
import com.cricauction.modules.ground.entity.Ground;
import com.cricauction.modules.ground.entity.GroundPhoto;
import com.cricauction.modules.ground.entity.GroundReview;
import com.cricauction.modules.ground.repository.GroundPhotoRepository;
import com.cricauction.modules.ground.repository.GroundRepository;
import com.cricauction.modules.ground.repository.GroundReviewRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class GroundPersistenceService {

    private final GroundRepository groundRepository;
    private final GroundPhotoRepository groundPhotoRepository;
    private final GroundReviewRepository groundReviewRepository;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    public void acquireGroundAdvisoryLock(Long groundOrUserId) {
        try {
            jdbcTemplate.query("SELECT pg_advisory_xact_lock(?)", ps -> ps.setLong(1, 17000000000L + groundOrUserId), rs -> null);
        } catch (BadSqlGrammarException ex) {
            log.debug("pg_advisory_xact_lock bypassed on non-PostgreSQL database: {}", ex.getMessage());
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CreateGroundResponse registerGround(User owner, CreateGroundRequest request) {
        acquireGroundAdvisoryLock(owner.getId());

        String groundPublicId = "gnd_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);

        String pitchTypesJson = toJson(request.getPitchTypes() != null && !request.getPitchTypes().isEmpty()
                ? request.getPitchTypes() : List.of("Turf"));
        String facilitiesJson = toJson(request.getFacilities() != null && !request.getFacilities().isEmpty()
                ? request.getFacilities() : List.of("Flood lights", "Changing rooms", "Parking"));
        String availableFormatsJson = toJson(request.getAvailableFormats() != null && !request.getAvailableFormats().isEmpty()
                ? request.getAvailableFormats() : List.of("T20", "T10", "Box Cricket"));

        Ground ground = Ground.builder()
                .publicId(groundPublicId)
                .owner(owner)
                .name(request.getName().trim())
                .address(request.getAddress().trim())
                .city(request.getCity().trim())
                .state(request.getState() != null ? request.getState().trim() : "Gujarat")
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .pitchTypes(pitchTypesJson)
                .facilities(facilitiesJson)
                .pitchCount(request.getPitchCount() != null && request.getPitchCount() > 0 ? request.getPitchCount() : 1)
                .capacity(request.getCapacity() != null && request.getCapacity() > 0 ? request.getCapacity() : 200)
                .contactName(request.getContactName() != null ? request.getContactName().trim() : owner.getFullName())
                .contactMobile(request.getContactMobile() != null ? request.getContactMobile().trim() : owner.getMobile())
                .pricePerHour(request.getPricePerHour())
                .availableFormats(availableFormatsJson)
                .rating(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .reviewsCount(0)
                .status("APPROVED")
                .build();

        Ground savedGround = groundRepository.save(ground);

        if (request.getPhotos() != null && !request.getPhotos().isEmpty()) {
            int order = 1;
            List<GroundPhoto> photos = new ArrayList<>();
            for (String url : request.getPhotos()) {
                if (url != null && !url.isBlank()) {
                    photos.add(GroundPhoto.builder()
                            .ground(savedGround)
                            .photoUrl(url.trim())
                            .displayOrder(order++)
                            .build());
                }
            }
            if (!photos.isEmpty()) {
                groundPhotoRepository.saveAll(photos);
            }
        }

        return CreateGroundResponse.builder()
                .groundId(savedGround.getPublicId())
                .name(savedGround.getName())
                .status(savedGround.getStatus())
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UploadGroundPhotosResponse uploadPhotos(User user, Ground ground, List<String> photoUrls) {
        validateGroundOwnershipOrAdmin(user, ground);
        acquireGroundAdvisoryLock(ground.getId());

        List<GroundPhoto> existing = groundPhotoRepository.findByGroundIdOrderByDisplayOrderAsc(ground.getId());
        int nextOrder = existing.size() + 1;

        List<GroundPhoto> newPhotos = new ArrayList<>();
        List<String> uploadedUrls = new ArrayList<>();
        for (String url : photoUrls) {
            if (url != null && !url.isBlank()) {
                String cleanUrl = url.trim();
                newPhotos.add(GroundPhoto.builder()
                        .ground(ground)
                        .photoUrl(cleanUrl)
                        .displayOrder(nextOrder++)
                        .build());
                uploadedUrls.add(cleanUrl);
            }
        }

        if (!newPhotos.isEmpty()) {
            groundPhotoRepository.saveAll(newPhotos);
        }

        return UploadGroundPhotosResponse.builder()
                .uploadedUrls(uploadedUrls)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CreateGroundReviewResponse rateAndReviewGround(User user, Ground ground, CreateGroundReviewRequest request) {
        acquireGroundAdvisoryLock(ground.getId());

        String reviewPublicId = "rev_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6);

        GroundReview review = GroundReview.builder()
                .publicId(reviewPublicId)
                .ground(ground)
                .user(user)
                .rating(request.getRating())
                .review(request.getReview() != null ? request.getReview().trim() : null)
                .playedAt(request.getPlayedAt())
                .build();

        groundReviewRepository.save(review);

        // Recalculate average rating and reviews count atomically
        Double avgRating = groundReviewRepository.calculateAverageRating(ground.getId());
        long totalReviews = groundReviewRepository.countByGroundId(ground.getId());
        BigDecimal newAverage = BigDecimal.valueOf(avgRating != null ? Math.round(avgRating * 100.0) / 100.0 : request.getRating().doubleValue())
                .setScale(2, RoundingMode.HALF_UP);

        groundRepository.updateRatingAndReviewsCount(ground.getId(), newAverage, (int) totalReviews, Instant.now());

        return CreateGroundReviewResponse.builder()
                .reviewId(reviewPublicId)
                .rating(request.getRating())
                .newAverageRating(newAverage)
                .build();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updateGround(User user, Ground ground, UpdateGroundRequest request) {
        validateGroundOwnershipOrAdmin(user, ground);
        acquireGroundAdvisoryLock(ground.getId());

        if (request.getName() != null && !request.getName().isBlank()) {
            ground.setName(request.getName().trim());
        }
        if (request.getAddress() != null && !request.getAddress().isBlank()) {
            ground.setAddress(request.getAddress().trim());
        }
        if (request.getCity() != null && !request.getCity().isBlank()) {
            ground.setCity(request.getCity().trim());
        }
        if (request.getState() != null) {
            ground.setState(request.getState().trim());
        }
        if (request.getLatitude() != null) {
            ground.setLatitude(request.getLatitude());
        }
        if (request.getLongitude() != null) {
            ground.setLongitude(request.getLongitude());
        }
        if (request.getPitchTypes() != null && !request.getPitchTypes().isEmpty()) {
            ground.setPitchTypes(toJson(request.getPitchTypes()));
        }
        if (request.getFacilities() != null && !request.getFacilities().isEmpty()) {
            ground.setFacilities(toJson(request.getFacilities()));
        }
        if (request.getPitchCount() != null && request.getPitchCount() > 0) {
            ground.setPitchCount(request.getPitchCount());
        }
        if (request.getCapacity() != null && request.getCapacity() > 0) {
            ground.setCapacity(request.getCapacity());
        }
        if (request.getContactName() != null) {
            ground.setContactName(request.getContactName().trim());
        }
        if (request.getContactMobile() != null) {
            ground.setContactMobile(request.getContactMobile().trim());
        }
        if (request.getPricePerHour() != null) {
            ground.setPricePerHour(request.getPricePerHour());
        }
        if (request.getAvailableFormats() != null && !request.getAvailableFormats().isEmpty()) {
            ground.setAvailableFormats(toJson(request.getAvailableFormats()));
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            ground.setStatus(request.getStatus().trim());
        }

        groundRepository.save(ground);
    }

    private void validateGroundOwnershipOrAdmin(User user, Ground ground) {
        boolean isOwner = ground.getOwner().getId().equals(user.getId());
        if (!isOwner) {
            log.warn("Unauthorized modification attempt on ground {} by user {}", ground.getPublicId(), user.getId());
            throw new ForbiddenException("FORBIDDEN", "Only the ground owner or an administrator can perform this action.");
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            log.warn("Failed to serialize to JSON: {}", obj);
            return "[]";
        }
    }
}
