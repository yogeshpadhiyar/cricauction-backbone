package com.cricauction.modules.social.service;

import com.cricauction.modules.social.dto.request.*;
import com.cricauction.modules.social.dto.response.*;
import com.cricauction.security.UserPrincipal;

public interface SocialService {

    /**
     * API 63: Follow a User
     */
    FollowActionResponse followUser(UserPrincipal currentUser, FollowUserRequest request);

    /**
     * API 64: Unfollow a User
     */
    FollowActionResponse unfollowUser(UserPrincipal currentUser, String targetUserId);

    /**
     * API 65: Get My Followers List
     */
    PagedDataResponse<FollowerItemResponse> getFollowers(UserPrincipal currentUser, int page, int limit, String search);

    /**
     * API 66: Get My Following List
     */
    PagedDataResponse<FollowingItemResponse> getFollowing(UserPrincipal currentUser, int page, int limit, String search);

    /**
     * API 67: Get Activity Feed (Home Feed)
     */
    PagedDataResponse<ActivityFeedItemResponse> getActivityFeed(UserPrincipal currentUser, int page, int limit, String type);

    /**
     * API 68: Cheer a Feed Post
     */
    CheerActionResponse cheerFeed(UserPrincipal currentUser, String feedId);

    /**
     * API 69: Uncheer a Feed Post
     */
    CheerActionResponse uncheerFeed(UserPrincipal currentUser, String feedId);

    /**
     * API 70: Add Comment on Feed Post
     */
    FeedCommentResponse addComment(UserPrincipal currentUser, String feedId, AddCommentRequest request);

    /**
     * API 71: List Comments on Feed Post
     */
    PagedDataResponse<FeedCommentResponse> getComments(String feedId, int page, int limit);

    /**
     * API 72: Get a User's Public Profile & Social Summary
     */
    PublicProfileResponse getPublicProfile(UserPrincipal currentUser, String userId);

    /**
     * Helper to publish feed event
     */
    void publishFeedEvent(Long userId, String type, String contentJson);
}
