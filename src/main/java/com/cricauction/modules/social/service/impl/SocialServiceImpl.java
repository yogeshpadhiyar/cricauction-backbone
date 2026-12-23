package com.cricauction.modules.social.service.impl;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.social.dto.request.*;
import com.cricauction.modules.social.dto.response.*;
import com.cricauction.modules.social.entity.ActivityFeed;
import com.cricauction.modules.social.service.SocialPersistenceService;
import com.cricauction.modules.social.service.SocialQueryService;
import com.cricauction.modules.social.service.SocialService;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SocialServiceImpl implements SocialService {

    private final SocialQueryService queryService;
    private final SocialPersistenceService persistenceService;

    @Override
    public FollowActionResponse followUser(UserPrincipal currentUser, FollowUserRequest request) {
        User follower = queryService.findUser(String.valueOf(currentUser.getId()));
        User target = queryService.findUser(request.getTargetUserId());
        FollowActionResponse response = persistenceService.followUser(follower, target);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public FollowActionResponse unfollowUser(UserPrincipal currentUser, String targetUserId) {
        User follower = queryService.findUser(String.valueOf(currentUser.getId()));
        User target = queryService.findUser(targetUserId);
        FollowActionResponse response = persistenceService.unfollowUser(follower, target);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public PagedDataResponse<FollowerItemResponse> getFollowers(UserPrincipal currentUser, int page, int limit, String search) {
        return queryService.getFollowers(currentUser, page, limit, search);
    }

    @Override
    public PagedDataResponse<FollowingItemResponse> getFollowing(UserPrincipal currentUser, int page, int limit, String search) {
        return queryService.getFollowing(currentUser, page, limit, search);
    }

    @Override
    public PagedDataResponse<ActivityFeedItemResponse> getActivityFeed(UserPrincipal currentUser, int page, int limit, String type) {
        return queryService.getActivityFeed(currentUser, page, limit, type);
    }

    @Override
    public CheerActionResponse cheerFeed(UserPrincipal currentUser, String feedId) {
        ActivityFeed feed = queryService.findFeed(feedId);
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        CheerActionResponse response = persistenceService.cheerFeed(feed, user);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public CheerActionResponse uncheerFeed(UserPrincipal currentUser, String feedId) {
        ActivityFeed feed = queryService.findFeed(feedId);
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        CheerActionResponse response = persistenceService.uncheerFeed(feed, user);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public FeedCommentResponse addComment(UserPrincipal currentUser, String feedId, AddCommentRequest request) {
        ActivityFeed feed = queryService.findFeed(feedId);
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        FeedCommentResponse response = persistenceService.addComment(feed, user, request.getText());
        queryService.invalidateCache();
        return response;
    }

    @Override
    public PagedDataResponse<FeedCommentResponse> getComments(String feedId, int page, int limit) {
        return queryService.getComments(feedId, page, limit);
    }

    @Override
    public PublicProfileResponse getPublicProfile(UserPrincipal currentUser, String userId) {
        return queryService.getPublicProfile(currentUser, userId);
    }

    @Override
    public void publishFeedEvent(Long userId, String type, String contentJson) {
        User user = queryService.findUser(String.valueOf(userId));
        persistenceService.publishFeedEvent(user, type, contentJson);
        queryService.invalidateCache();
    }
}
