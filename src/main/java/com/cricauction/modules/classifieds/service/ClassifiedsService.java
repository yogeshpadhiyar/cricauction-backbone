package com.cricauction.modules.classifieds.service;

import com.cricauction.modules.classifieds.dto.request.*;
import com.cricauction.modules.classifieds.dto.response.*;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;

public interface ClassifiedsService {

    /**
     * API 92: Create a Classifieds Post
     */
    CreateClassifiedsPostResponse createPost(UserPrincipal currentUser, CreateClassifiedsPostRequest request);

    /**
     * API 93: List Classifieds Posts (Community Feed)
     */
    PagedDataResponse<ClassifiedsPostItemResponse> listPosts(String type, String city, String state, String format, String playerRole, int page, int limit);

    /**
     * API 94: Get Classifieds Post Detail
     */
    ClassifiedsPostDetailResponse getPostDetail(String postId);

    /**
     * API 95: Respond / Express Interest to a Classifieds Post
     */
    RespondClassifiedsResponse respondToPost(UserPrincipal currentUser, String postId, RespondClassifiedsRequest request);

    /**
     * API 96: List My Classifieds Posts
     */
    PagedDataResponse<ClassifiedsPostItemResponse> listMyPosts(UserPrincipal currentUser, String status, int page, int limit);

    /**
     * API 97: List Responses Received for My Post
     */
    ClassifiedsResponsesListResponse listResponses(UserPrincipal currentUser, String postId);

    /**
     * API 98: Update / Edit Classifieds Post
     */
    void updatePost(UserPrincipal currentUser, String postId, UpdateClassifiedsPostRequest request);

    /**
     * API 99: Close / Delete a Classifieds Post
     */
    void closePost(UserPrincipal currentUser, String postId);

    /**
     * API 100: Report a Classifieds Post (Spam/Abuse)
     */
    void reportPost(UserPrincipal currentUser, String postId, ReportClassifiedsRequest request);

    /**
     * API 101: Get Classifieds Statistics (For Admin Dashboard)
     */
    ClassifiedsStatsResponse getAdminStats();

    /**
     * API 102: Feature / Boost a Classifieds Post (Premium)
     */
    BoostClassifiedsResponse boostPost(UserPrincipal currentUser, String postId, BoostClassifiedsRequest request);

    /**
     * API 103: Get Nearby / Location-Based Classifieds
     */
    PagedDataResponse<ClassifiedsPostItemResponse> getNearbyClassifieds(Double lat, Double lon, Double radiusKm, String type, int page, int limit);
}
