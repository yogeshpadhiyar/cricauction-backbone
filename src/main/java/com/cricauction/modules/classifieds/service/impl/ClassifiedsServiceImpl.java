package com.cricauction.modules.classifieds.service.impl;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.classifieds.dto.request.*;
import com.cricauction.modules.classifieds.dto.response.*;
import com.cricauction.modules.classifieds.entity.ClassifiedsPost;
import com.cricauction.modules.classifieds.service.ClassifiedsPersistenceService;
import com.cricauction.modules.classifieds.service.ClassifiedsQueryService;
import com.cricauction.modules.classifieds.service.ClassifiedsService;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClassifiedsServiceImpl implements ClassifiedsService {

    private final ClassifiedsQueryService queryService;
    private final ClassifiedsPersistenceService persistenceService;

    @Override
    public CreateClassifiedsPostResponse createPost(UserPrincipal currentUser, CreateClassifiedsPostRequest request) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        CreateClassifiedsPostResponse response = persistenceService.createPost(user, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public PagedDataResponse<ClassifiedsPostItemResponse> listPosts(String type, String city, String state, String format, String playerRole, int page, int limit) {
        return queryService.listPosts(type, city, state, format, playerRole, page, limit);
    }

    @Override
    public ClassifiedsPostDetailResponse getPostDetail(String postId) {
        return queryService.getPostDetail(postId);
    }

    @Override
    public RespondClassifiedsResponse respondToPost(UserPrincipal currentUser, String postId, RespondClassifiedsRequest request) {
        ClassifiedsPost post = queryService.findPost(postId);
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        RespondClassifiedsResponse response = persistenceService.respondToPost(user, post, request.getMessage());
        queryService.invalidateCache();
        return response;
    }

    @Override
    public PagedDataResponse<ClassifiedsPostItemResponse> listMyPosts(UserPrincipal currentUser, String status, int page, int limit) {
        return queryService.listMyPosts(currentUser, status, page, limit);
    }

    @Override
    public ClassifiedsResponsesListResponse listResponses(UserPrincipal currentUser, String postId) {
        return queryService.listResponses(currentUser, postId);
    }

    @Override
    public void updatePost(UserPrincipal currentUser, String postId, UpdateClassifiedsPostRequest request) {
        ClassifiedsPost post = queryService.findPost(postId);
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        persistenceService.updatePost(user, post, request);
        queryService.invalidateCache();
    }

    @Override
    public void closePost(UserPrincipal currentUser, String postId) {
        ClassifiedsPost post = queryService.findPost(postId);
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        persistenceService.closePost(user, post);
        queryService.invalidateCache();
    }

    @Override
    public void reportPost(UserPrincipal currentUser, String postId, ReportClassifiedsRequest request) {
        ClassifiedsPost post = queryService.findPost(postId);
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        persistenceService.reportPost(user, post, request.getReason(), request.getDescription());
    }

    @Override
    public ClassifiedsStatsResponse getAdminStats() {
        return queryService.getAdminStats();
    }

    @Override
    public BoostClassifiedsResponse boostPost(UserPrincipal currentUser, String postId, BoostClassifiedsRequest request) {
        ClassifiedsPost post = queryService.findPost(postId);
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        BoostClassifiedsResponse response = persistenceService.boostPost(user, post, request.getDurationDays(), request.getTargetScope());
        queryService.invalidateCache();
        return response;
    }

    @Override
    public PagedDataResponse<ClassifiedsPostItemResponse> getNearbyClassifieds(Double lat, Double lon, Double radiusKm, String type, int page, int limit) {
        return queryService.getNearbyClassifieds(lat, lon, radiusKm, type, page, limit);
    }
}
