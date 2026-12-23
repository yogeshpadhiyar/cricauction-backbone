package com.cricauction.modules.ground.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.auth.repository.UserRepository;
import com.cricauction.modules.ground.dto.response.*;
import com.cricauction.modules.ground.entity.Ground;
import com.cricauction.modules.ground.entity.GroundPhoto;
import com.cricauction.modules.ground.entity.GroundReview;
import com.cricauction.modules.ground.repository.GroundPhotoRepository;
import com.cricauction.modules.ground.repository.GroundRepository;
import com.cricauction.modules.ground.repository.GroundReviewRepository;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GroundQueryService {

    private final GroundRepository groundRepository;
    private final GroundPhotoRepository groundPhotoRepository;
    private final GroundReviewRepository groundReviewRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    private final BoundedLruCache<String, Object> groundCache = new BoundedLruCache<>(500, 5);

    public void invalidateCache() {
        groundCache.clear();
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

    public Ground findGround(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_GROUND_ID", "Ground identifier cannot be empty.");
        }
        return groundRepository.findByIdentifier(identifier.trim())
                .orElseThrow(() -> new ResourceNotFoundException("GROUND_NOT_FOUND", "Ground not found: " + identifier));
    }

    @SuppressWarnings("unchecked")
    public PagedDataResponse<GroundItemResponse> searchGrounds(
            String city, String pitchType, String format, String facility, int page, int limit) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = (limit <= 0 || limit > 100) ? 10 : limit;

        String cacheKey = "search:" + city + ":" + pitchType + ":" + format + ":" + facility + ":" + page + ":" + limit;
        Object cached = groundCache.get(cacheKey);
        if (cached instanceof PagedDataResponse) {
            return (PagedDataResponse<GroundItemResponse>) cached;
        }

        String filterPitch = (pitchType != null && !pitchType.equalsIgnoreCase("All")) ? pitchType.trim() : null;

        PageRequest pageRequest = PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.DESC, "rating", "id"));
        Page<Ground> groundsPage = groundRepository.searchGrounds(
                (city != null && !city.isBlank()) ? city.trim() : null,
                filterPitch,
                (format != null && !format.isBlank()) ? format.trim() : null,
                (facility != null && !facility.isBlank()) ? facility.trim() : null,
                pageRequest
        );

        List<GroundItemResponse> items = groundsPage.getContent().stream()
                .map(this::mapToItemResponse)
                .collect(Collectors.toList());

        PagedDataResponse.PaginationDto pagination = PagedDataResponse.PaginationDto.builder()
                .page(page)
                .limit(pageSize)
                .total(groundsPage.getTotalElements())
                .totalPages(groundsPage.getTotalPages())
                .hasNext(groundsPage.hasNext())
                .build();

        PagedDataResponse<GroundItemResponse> result = PagedDataResponse.<GroundItemResponse>builder()
                .items(items)
                .pagination(pagination)
                .build();

        groundCache.put(cacheKey, result);
        return result;
    }

    public GroundDetailResponse getGroundDetails(String groundId) {
        String cacheKey = "detail:" + groundId;
        Object cached = groundCache.get(cacheKey);
        if (cached instanceof GroundDetailResponse response) {
            return response;
        }

        Ground ground = findGround(groundId);
        List<String> photos = groundPhotoRepository.findByGroundIdOrderByDisplayOrderAsc(ground.getId()).stream()
                .map(GroundPhoto::getPhotoUrl)
                .collect(Collectors.toList());

        GroundDetailResponse response = GroundDetailResponse.builder()
                .groundId(ground.getPublicId())
                .name(ground.getName())
                .address(ground.getAddress())
                .city(ground.getCity())
                .state(ground.getState())
                .latitude(ground.getLatitude())
                .longitude(ground.getLongitude())
                .pitchTypes(parseJsonList(ground.getPitchTypes()))
                .facilities(parseJsonList(ground.getFacilities()))
                .pitchCount(ground.getPitchCount())
                .capacity(ground.getCapacity())
                .contactName(ground.getContactName())
                .contactMobile(ground.getContactMobile())
                .pricePerHour(ground.getPricePerHour())
                .availableFormats(parseJsonList(ground.getAvailableFormats()))
                .rating(ground.getRating())
                .reviewsCount(ground.getReviewsCount())
                .photos(photos)
                .build();

        groundCache.put(cacheKey, response);
        return response;
    }

    @SuppressWarnings("unchecked")
    public GroundReviewsListResponse getGroundReviews(String groundId, int page, int limit) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = (limit <= 0 || limit > 100) ? 10 : limit;

        Ground ground = findGround(groundId);

        String cacheKey = "reviews:" + ground.getId() + ":" + page + ":" + limit;
        Object cached = groundCache.get(cacheKey);
        if (cached instanceof GroundReviewsListResponse reviewsResponse) {
            return reviewsResponse;
        }

        PageRequest pageRequest = PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<GroundReview> reviewsPage = groundReviewRepository.findByGroundIdOrderByCreatedAtDesc(ground.getId(), pageRequest);

        List<GroundReviewItemResponse> items = reviewsPage.getContent().stream()
                .map(r -> GroundReviewItemResponse.builder()
                        .reviewId(r.getPublicId())
                        .rating(r.getRating())
                        .review(r.getReview())
                        .author(GroundReviewItemResponse.ReviewAuthorDto.builder()
                                .userId("usr_" + r.getUser().getId())
                                .name(r.getUser().getFullName())
                                .photo(r.getUser().getProfilePhotoUrl())
                                .build())
                        .playedAt(r.getPlayedAt())
                        .createdAt(r.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        PagedDataResponse.PaginationDto pagination = PagedDataResponse.PaginationDto.builder()
                .page(page)
                .limit(pageSize)
                .total(reviewsPage.getTotalElements())
                .totalPages(reviewsPage.getTotalPages())
                .hasNext(reviewsPage.hasNext())
                .build();

        GroundReviewsListResponse response = GroundReviewsListResponse.builder()
                .averageRating(ground.getRating())
                .reviewsCount(ground.getReviewsCount())
                .items(items)
                .pagination(pagination)
                .build();

        groundCache.put(cacheKey, response);
        return response;
    }

    private GroundItemResponse mapToItemResponse(Ground ground) {
        List<String> photos = groundPhotoRepository.findByGroundIdOrderByDisplayOrderAsc(ground.getId()).stream()
                .map(GroundPhoto::getPhotoUrl)
                .collect(Collectors.toList());

        return GroundItemResponse.builder()
                .groundId(ground.getPublicId())
                .name(ground.getName())
                .address(ground.getAddress())
                .city(ground.getCity())
                .pitchTypes(parseJsonList(ground.getPitchTypes()))
                .facilities(parseJsonList(ground.getFacilities()))
                .pitchCount(ground.getPitchCount())
                .pricePerHour(ground.getPricePerHour())
                .rating(ground.getRating())
                .reviewsCount(ground.getReviewsCount())
                .photos(photos)
                .distanceKm(null)
                .build();
    }

    public List<String> parseJsonList(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("Failed to parse JSON string: {}", json);
            return Collections.emptyList();
        }
    }
}
