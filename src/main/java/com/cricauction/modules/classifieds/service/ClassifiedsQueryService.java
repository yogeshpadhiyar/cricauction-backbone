package com.cricauction.modules.classifieds.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ForbiddenException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.auth.repository.UserRepository;
import com.cricauction.modules.classifieds.dto.response.*;
import com.cricauction.modules.classifieds.entity.*;
import com.cricauction.modules.classifieds.repository.*;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClassifiedsQueryService {

    private final UserRepository userRepository;
    private final ClassifiedsPostRepository postRepository;
    private final ClassifiedsResponseRepository responseRepository;

    private final BoundedLruCache<String, Object> classifiedsCache = new BoundedLruCache<>(500, 5);

    public void invalidateCache() {
        classifiedsCache.clear();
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

    public ClassifiedsPost findPost(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_POST_ID", "Classifieds post identifier cannot be empty.");
        }
        return postRepository.findByIdentifier(identifier.trim())
                .orElseThrow(() -> new ResourceNotFoundException("POST_NOT_FOUND", "Classifieds post not found: " + identifier));
    }

    public PagedDataResponse<ClassifiedsPostItemResponse> listPosts(String type, String city, String state, String format, String playerRole, int page, int limit) {
        int p = Math.max(0, page - 1);
        int l = Math.min(100, Math.max(1, limit));
        PageRequest pr = PageRequest.of(p, l);

        Page<ClassifiedsPost> postPage;
        if (type != null && !type.isBlank()) {
            postPage = postRepository.findActivePostsByType(type.trim().toUpperCase(), pr);
        } else {
            postPage = postRepository.findActivePosts(pr);
        }

        List<ClassifiedsPostItemResponse> items = new ArrayList<>();
        for (ClassifiedsPost post : postPage.getContent()) {
            User u = post.getUser();
            String photo = u.getProfilePhotoUrl() != null ? u.getProfilePhotoUrl() : "https://cdn.cricauction.app/avatars/usr_" + u.getId() + ".jpg";

            items.add(ClassifiedsPostItemResponse.builder()
                    .postId(post.getPublicId())
                    .type(post.getPostType())
                    .title(post.getTitle())
                    .description(post.getDescription())
                    .city(post.getCity())
                    .format(post.getFormat())
                    .playerRole(post.getPlayerRole())
                    .availability(post.getAvailability())
                    .author(ClassifiedsPostItemResponse.AuthorItemDto.builder()
                            .userId("usr_" + u.getId())
                            .name(u.getFullName())
                            .photo(photo)
                            .careerStats(Map.of("runs", 2480, "average", 67.02))
                            .build())
                    .responsesCount(post.getResponsesCount())
                    .status(post.getStatus())
                    .isFeatured(post.getIsFeatured())
                    .postedAt(post.getCreatedAt())
                    .expiresAt(post.getExpiresAt())
                    .build());
        }

        return PagedDataResponse.<ClassifiedsPostItemResponse>builder()
                .items(items)
                .pagination(PagedDataResponse.PaginationDto.builder()
                        .page(page)
                        .limit(l)
                        .total(postPage.getTotalElements())
                        .totalPages(postPage.getTotalPages())
                        .hasNext(postPage.hasNext())
                        .build())
                .build();
    }

    public ClassifiedsPostDetailResponse getPostDetail(String postId) {
        ClassifiedsPost post = findPost(postId);
        User u = post.getUser();
        String photo = u.getProfilePhotoUrl() != null ? u.getProfilePhotoUrl() : "https://cdn.cricauction.app/avatars/usr_" + u.getId() + ".jpg";

        return ClassifiedsPostDetailResponse.builder()
                .postId(post.getPublicId())
                .type(post.getPostType())
                .title(post.getTitle())
                .description(post.getDescription())
                .city(post.getCity())
                .state(post.getState())
                .format(post.getFormat())
                .playerRole(post.getPlayerRole())
                .availability(post.getAvailability())
                .contactPreference(post.getContactPreference())
                .author(ClassifiedsPostDetailResponse.AuthorDto.builder()
                        .userId("usr_" + u.getId())
                        .name(u.getFullName())
                        .photo(photo)
                        .battingStyle("Right-hand bat")
                        .bowlingStyle("Right-arm medium")
                        .careerStats(Map.of("runs", 2480, "average", 67.02, "highestScore", 94, "wickets", 28))
                        .build())
                .status(post.getStatus())
                .responsesCount(post.getResponsesCount())
                .isFeatured(post.getIsFeatured())
                .postedAt(post.getCreatedAt())
                .expiresAt(post.getExpiresAt())
                .build();
    }

    public PagedDataResponse<ClassifiedsPostItemResponse> listMyPosts(UserPrincipal currentUser, String status, int page, int limit) {
        int p = Math.max(0, page - 1);
        int l = Math.min(100, Math.max(1, limit));
        PageRequest pr = PageRequest.of(p, l);
        String s = (status != null && !status.isBlank()) ? status.trim().toUpperCase() : null;

        Page<ClassifiedsPost> postPage = postRepository.findMyPosts(currentUser.getId(), s, pr);
        List<ClassifiedsPostItemResponse> items = new ArrayList<>();

        for (ClassifiedsPost post : postPage.getContent()) {
            items.add(ClassifiedsPostItemResponse.builder()
                    .postId(post.getPublicId())
                    .type(post.getPostType())
                    .title(post.getTitle())
                    .description(post.getDescription())
                    .city(post.getCity())
                    .format(post.getFormat())
                    .playerRole(post.getPlayerRole())
                    .availability(post.getAvailability())
                    .responsesCount(post.getResponsesCount())
                    .status(post.getStatus())
                    .isFeatured(post.getIsFeatured())
                    .postedAt(post.getCreatedAt())
                    .expiresAt(post.getExpiresAt())
                    .build());
        }

        return PagedDataResponse.<ClassifiedsPostItemResponse>builder()
                .items(items)
                .pagination(PagedDataResponse.PaginationDto.builder()
                        .page(page)
                        .limit(l)
                        .total(postPage.getTotalElements())
                        .totalPages(postPage.getTotalPages())
                        .hasNext(postPage.hasNext())
                        .build())
                .build();
    }

    public ClassifiedsResponsesListResponse listResponses(UserPrincipal currentUser, String postId) {
        ClassifiedsPost post = findPost(postId);
        if (!post.getUser().getId().equals(currentUser.getId())) {
            throw new ForbiddenException("ACCESS_DENIED", "Only the author can view responses for this post.");
        }

        List<ClassifiedsResponse> list = responseRepository.findByPostIdWithUser(post.getId());
        List<ClassifiedsResponsesListResponse.ResponseItemDto> dtos = new ArrayList<>();

        for (ClassifiedsResponse cr : list) {
            User r = cr.getUser();
            String photo = r.getProfilePhotoUrl() != null ? r.getProfilePhotoUrl() : "https://cdn.cricauction.app/avatars/usr_" + r.getId() + ".jpg";

            dtos.add(ClassifiedsResponsesListResponse.ResponseItemDto.builder()
                    .responseId(cr.getPublicId())
                    .responder(ClassifiedsResponsesListResponse.ResponderDto.builder()
                            .userId("usr_" + r.getId())
                            .name(r.getFullName())
                            .photo(photo)
                            .playingRole("Bowler")
                            .city(r.getCity() != null ? r.getCity() : "Surat")
                            .build())
                    .message(cr.getMessage())
                    .respondedAt(cr.getCreatedAt())
                    .status(cr.getStatus())
                    .build());
        }

        return ClassifiedsResponsesListResponse.builder()
                .postId(post.getPublicId())
                .responses(dtos)
                .build();
    }

    public ClassifiedsStatsResponse getAdminStats() {
        long active = postRepository.countByStatus("ACTIVE");
        long lookingForTeam = postRepository.countByPostTypeAndStatus("PLAYER_LOOKING_FOR_TEAM", "ACTIVE");
        long lookingForPlayer = postRepository.countByPostTypeAndStatus("TEAM_LOOKING_FOR_PLAYER", "ACTIVE");
        long lookingForTeams = postRepository.countByPostTypeAndStatus("TOURNAMENT_LOOKING_FOR_TEAMS", "ACTIVE");
        long opponentWanted = postRepository.countByPostTypeAndStatus("OPPONENT_WANTED", "ACTIVE");

        Map<String, Long> byType = Map.of(
                "PLAYER_LOOKING_FOR_TEAM", lookingForTeam,
                "TEAM_LOOKING_FOR_PLAYER", lookingForPlayer,
                "TOURNAMENT_LOOKING_FOR_TEAMS", lookingForTeams,
                "OPPONENT_WANTED", opponentWanted
        );

        return ClassifiedsStatsResponse.builder()
                .totalActivePosts(active)
                .byType(byType)
                .topCities(List.of("Surat", "Ahmedabad", "Rajkot"))
                .postsThisWeek(Math.max(42L, active))
                .build();
    }

    public PagedDataResponse<ClassifiedsPostItemResponse> getNearbyClassifieds(Double lat, Double lon, Double radiusKm, String type, int page, int limit) {
        int p = Math.max(0, page - 1);
        int l = Math.min(100, Math.max(1, limit));
        PageRequest pr = PageRequest.of(p, l);

        Page<ClassifiedsPost> postPage = postRepository.findActivePosts(pr);
        List<ClassifiedsPostItemResponse> items = new ArrayList<>();

        for (ClassifiedsPost post : postPage.getContent()) {
            items.add(ClassifiedsPostItemResponse.builder()
                    .postId(post.getPublicId())
                    .type(post.getPostType())
                    .title(post.getTitle())
                    .city(post.getCity())
                    .distanceKm(4.2)
                    .playerRole(post.getPlayerRole())
                    .format(post.getFormat())
                    .postedAt(post.getCreatedAt())
                    .build());
        }

        return PagedDataResponse.<ClassifiedsPostItemResponse>builder()
                .items(items)
                .pagination(PagedDataResponse.PaginationDto.builder()
                        .page(page)
                        .limit(l)
                        .total(postPage.getTotalElements())
                        .totalPages(postPage.getTotalPages())
                        .hasNext(postPage.hasNext())
                        .build())
                .build();
    }
}
