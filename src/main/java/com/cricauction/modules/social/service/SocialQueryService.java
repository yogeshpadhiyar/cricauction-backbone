package com.cricauction.modules.social.service;

import com.cricauction.common.cache.BoundedLruCache;
import com.cricauction.common.exception.BadRequestException;
import com.cricauction.common.exception.ResourceNotFoundException;
import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.auth.repository.UserRepository;
import com.cricauction.modules.profile.entity.PlayerProfile;
import com.cricauction.modules.profile.repository.PlayerProfileRepository;
import com.cricauction.modules.social.dto.response.*;
import com.cricauction.modules.social.entity.*;
import com.cricauction.modules.social.repository.*;
import com.cricauction.security.UserPrincipal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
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
public class SocialQueryService {

    private final UserRepository userRepository;
    private final PlayerProfileRepository profileRepository;
    private final UserFollowRepository followRepository;
    private final ActivityFeedRepository feedRepository;
    private final FeedCheerRepository cheerRepository;
    private final FeedCommentRepository commentRepository;
    private final ObjectMapper objectMapper;

    private final BoundedLruCache<String, Object> socialCache = new BoundedLruCache<>(500, 5);

    public void invalidateCache() {
        socialCache.clear();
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

    public ActivityFeed findFeed(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new BadRequestException("INVALID_FEED_ID", "Feed identifier cannot be empty.");
        }
        return feedRepository.findByIdentifier(identifier.trim())
                .orElseThrow(() -> new ResourceNotFoundException("FEED_NOT_FOUND", "Activity feed post not found: " + identifier));
    }

    public PagedDataResponse<FollowerItemResponse> getFollowers(UserPrincipal currentUser, int page, int limit, String search) {
        int p = Math.max(0, page - 1);
        int l = Math.min(100, Math.max(1, limit));
        PageRequest pageRequest = PageRequest.of(p, l);

        Page<UserFollow> followPage;
        if (search != null && !search.isBlank()) {
            followPage = followRepository.findFollowersWithUserAndSearch(currentUser.getId(), search.trim(), pageRequest);
        } else {
            followPage = followRepository.findFollowersWithUser(currentUser.getId(), pageRequest);
        }

        List<FollowerItemResponse> items = new ArrayList<>();
        for (UserFollow uf : followPage.getContent()) {
            User follower = uf.getFollower();
            boolean followingBack = followRepository.existsByFollowerIdAndFollowingId(currentUser.getId(), follower.getId());
            Optional<PlayerProfile> prof = profileRepository.findByUserId(follower.getId());
            String role = prof.map(PlayerProfile::getPlayingRole).orElse("Batsman");

            items.add(FollowerItemResponse.builder()
                    .userId("usr_" + follower.getId())
                    .fullName(follower.getFullName())
                    .profilePhoto(follower.getProfilePhotoUrl() != null ? follower.getProfilePhotoUrl() : "https://cdn.cricauction.app/avatars/usr_" + follower.getId() + ".jpg")
                    .city(follower.getCity() != null ? follower.getCity() : "Surat")
                    .role(role)
                    .isFollowingBack(followingBack)
                    .followedSince(uf.getCreatedAt())
                    .build());
        }

        return PagedDataResponse.<FollowerItemResponse>builder()
                .items(items)
                .pagination(PagedDataResponse.PaginationDto.builder()
                        .page(page)
                        .limit(l)
                        .total(followPage.getTotalElements())
                        .totalPages(followPage.getTotalPages())
                        .hasNext(followPage.hasNext())
                        .build())
                .build();
    }

    public PagedDataResponse<FollowingItemResponse> getFollowing(UserPrincipal currentUser, int page, int limit, String search) {
        int p = Math.max(0, page - 1);
        int l = Math.min(100, Math.max(1, limit));
        PageRequest pageRequest = PageRequest.of(p, l);

        Page<UserFollow> followPage;
        if (search != null && !search.isBlank()) {
            followPage = followRepository.findFollowingWithUserAndSearch(currentUser.getId(), search.trim(), pageRequest);
        } else {
            followPage = followRepository.findFollowingWithUser(currentUser.getId(), pageRequest);
        }

        List<FollowingItemResponse> items = new ArrayList<>();
        for (UserFollow uf : followPage.getContent()) {
            User following = uf.getFollowing();
            boolean followsMeBack = followRepository.existsByFollowerIdAndFollowingId(following.getId(), currentUser.getId());
            Optional<PlayerProfile> prof = profileRepository.findByUserId(following.getId());
            String role = prof.map(PlayerProfile::getPlayingRole).orElse("Bowler");

            items.add(FollowingItemResponse.builder()
                    .userId("usr_" + following.getId())
                    .fullName(following.getFullName())
                    .profilePhoto(following.getProfilePhotoUrl() != null ? following.getProfilePhotoUrl() : "https://cdn.cricauction.app/avatars/usr_" + following.getId() + ".jpg")
                    .city(following.getCity() != null ? following.getCity() : "Surat")
                    .role(role)
                    .isFollowingBack(followsMeBack)
                    .build());
        }

        return PagedDataResponse.<FollowingItemResponse>builder()
                .items(items)
                .pagination(PagedDataResponse.PaginationDto.builder()
                        .page(page)
                        .limit(l)
                        .total(followPage.getTotalElements())
                        .totalPages(followPage.getTotalPages())
                        .hasNext(followPage.hasNext())
                        .build())
                .build();
    }

    public PagedDataResponse<ActivityFeedItemResponse> getActivityFeed(UserPrincipal currentUser, int page, int limit, String type) {
        int p = Math.max(0, page - 1);
        int l = Math.min(100, Math.max(1, limit));
        PageRequest pageRequest = PageRequest.of(p, l);

        boolean hasType = (type != null && !type.isBlank() && !type.equalsIgnoreCase("ALL"));
        Page<ActivityFeed> feedPage;

        if (hasType) {
            feedPage = feedRepository.findPersonalizedFeedByType(currentUser.getId(), type.trim(), pageRequest);
            if (feedPage.isEmpty()) {
                feedPage = feedRepository.findPublicFeedByType(type.trim(), pageRequest);
            }
        } else {
            feedPage = feedRepository.findPersonalizedFeed(currentUser.getId(), pageRequest);
            if (feedPage.isEmpty()) {
                feedPage = feedRepository.findPublicFeed(pageRequest);
            }
        }

        List<ActivityFeedItemResponse> items = new ArrayList<>();
        for (ActivityFeed f : feedPage.getContent()) {
            User actor = f.getUser();
            boolean hasCheered = cheerRepository.existsByFeedIdAndUserId(f.getId(), currentUser.getId());
            Map<String, Object> contentMap = Map.of("title", "Match highlight", "subtitle", "Community match");
            try {
                if (f.getContentJson() != null && !f.getContentJson().isBlank()) {
                    contentMap = objectMapper.readValue(f.getContentJson(), new TypeReference<>() {});
                }
            } catch (Exception ignored) {}

            String photo = actor.getProfilePhotoUrl() != null ? actor.getProfilePhotoUrl() : "https://cdn.cricauction.app/avatars/usr_" + actor.getId() + ".jpg";

            items.add(ActivityFeedItemResponse.builder()
                    .feedId(f.getPublicId())
                    .type(f.getActivityType())
                    .actor(ActivityFeedItemResponse.ActorDto.builder()
                            .userId("usr_" + actor.getId())
                            .name(actor.getFullName())
                            .photo(photo)
                            .build())
                    .content(contentMap)
                    .cheersCount(f.getCheersCount())
                    .commentsCount(f.getCommentsCount())
                    .hasUserCheered(hasCheered)
                    .createdAt(f.getCreatedAt())
                    .build());
        }

        return PagedDataResponse.<ActivityFeedItemResponse>builder()
                .items(items)
                .pagination(PagedDataResponse.PaginationDto.builder()
                        .page(page)
                        .limit(l)
                        .total(feedPage.getTotalElements())
                        .totalPages(feedPage.getTotalPages())
                        .hasNext(feedPage.hasNext())
                        .build())
                .build();
    }

    public PagedDataResponse<FeedCommentResponse> getComments(String feedId, int page, int limit) {
        ActivityFeed feed = findFeed(feedId);
        int p = Math.max(0, page - 1);
        int l = Math.min(100, Math.max(1, limit));

        Page<FeedComment> commentsPage = commentRepository.findByFeedIdWithUser(feed.getId(), PageRequest.of(p, l));
        List<FeedCommentResponse> items = new ArrayList<>();

        for (FeedComment c : commentsPage.getContent()) {
            User author = c.getUser();
            String photo = author.getProfilePhotoUrl() != null ? author.getProfilePhotoUrl() : "https://cdn.cricauction.app/avatars/usr_" + author.getId() + ".jpg";

            items.add(FeedCommentResponse.builder()
                    .commentId(c.getPublicId())
                    .text(c.getCommentText())
                    .author(FeedCommentResponse.AuthorDto.builder()
                            .userId("usr_" + author.getId())
                            .name(author.getFullName())
                            .photo(photo)
                            .build())
                    .createdAt(c.getCreatedAt())
                    .build());
        }

        return PagedDataResponse.<FeedCommentResponse>builder()
                .items(items)
                .pagination(PagedDataResponse.PaginationDto.builder()
                        .page(page)
                        .limit(l)
                        .total(commentsPage.getTotalElements())
                        .totalPages(commentsPage.getTotalPages())
                        .hasNext(commentsPage.hasNext())
                        .build())
                .build();
    }

    public PublicProfileResponse getPublicProfile(UserPrincipal currentUser, String userId) {
        User target = findUser(userId);
        Optional<PlayerProfile> profOpt = profileRepository.findByUserId(target.getId());

        long followersCount = followRepository.countByFollowingId(target.getId());
        long followingCount = followRepository.countByFollowerId(target.getId());

        boolean isFollowing = currentUser != null && followRepository.existsByFollowerIdAndFollowingId(currentUser.getId(), target.getId());
        boolean isFollowedByThem = currentUser != null && followRepository.existsByFollowerIdAndFollowingId(target.getId(), currentUser.getId());

        String photo = target.getProfilePhotoUrl() != null ? target.getProfilePhotoUrl() : "https://cdn.cricauction.app/avatars/usr_" + target.getId() + ".jpg";

        PlayerProfile prof = profOpt.orElse(null);

        return PublicProfileResponse.builder()
                .userId("usr_" + target.getId())
                .fullName(target.getFullName())
                .profilePhoto(photo)
                .city(target.getCity() != null ? target.getCity() : "Surat, Gujarat")
                .playingRole(prof != null && prof.getPlayingRole() != null ? prof.getPlayingRole() : "Batsman")
                .battingStyle(prof != null && prof.getBattingStyle() != null ? prof.getBattingStyle() : "Right-hand bat")
                .bowlingStyle(prof != null && prof.getBowlingStyle() != null ? prof.getBowlingStyle() : "Right-arm medium")
                .jerseyNumber(prof != null ? prof.getJerseyNumber() : 18)
                .bio(target.getBio() != null ? target.getBio() : "Cricket enthusiast. Love pressure situations.")
                .isFollowing(isFollowing)
                .isFollowedByThem(isFollowedByThem)
                .followersCount(followersCount)
                .followingCount(followingCount)
                .tournamentsPlayed(prof != null && prof.getPastTournaments() != null ? prof.getPastTournaments() : 12)
                .recentBadges(List.of(Map.of(
                        "badgeId", "badge_century_king",
                        "name", "Century King",
                        "icon", "https://cdn.cricauction.app/badges/century_king.png"
                )))
                .careerHighlights(Map.of(
                        "highestScore", prof != null && prof.getHighestScore() != null ? prof.getHighestScore() : 94,
                        "totalRuns", 2480,
                        "wickets", 12
                ))
                .build();
    }
}
