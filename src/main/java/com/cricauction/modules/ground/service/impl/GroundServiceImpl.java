package com.cricauction.modules.ground.service.impl;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.ground.dto.request.CreateGroundRequest;
import com.cricauction.modules.ground.dto.request.CreateGroundReviewRequest;
import com.cricauction.modules.ground.dto.request.UpdateGroundRequest;
import com.cricauction.modules.ground.dto.response.*;
import com.cricauction.modules.ground.entity.Ground;
import com.cricauction.modules.ground.service.GroundPersistenceService;
import com.cricauction.modules.ground.service.GroundQueryService;
import com.cricauction.modules.ground.service.GroundService;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class GroundServiceImpl implements GroundService {

    private final GroundQueryService queryService;
    private final GroundPersistenceService persistenceService;

    @Override
    public CreateGroundResponse registerGround(UserPrincipal currentUser, CreateGroundRequest request) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        CreateGroundResponse response = persistenceService.registerGround(user, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public PagedDataResponse<GroundItemResponse> searchGrounds(
            String city, String pitchType, String format, String facilities, int page, int limit) {
        return queryService.searchGrounds(city, pitchType, format, facilities, page, limit);
    }

    @Override
    public GroundDetailResponse getGroundDetails(String groundId) {
        return queryService.getGroundDetails(groundId);
    }

    @Override
    public UploadGroundPhotosResponse uploadPhotos(UserPrincipal currentUser, String groundId, List<String> photoUrls) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        Ground ground = queryService.findGround(groundId);
        UploadGroundPhotosResponse response = persistenceService.uploadPhotos(user, ground, photoUrls);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public CreateGroundReviewResponse rateAndReviewGround(UserPrincipal currentUser, String groundId, CreateGroundReviewRequest request) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        Ground ground = queryService.findGround(groundId);
        CreateGroundReviewResponse response = persistenceService.rateAndReviewGround(user, ground, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public GroundReviewsListResponse getGroundReviews(String groundId, int page, int limit) {
        return queryService.getGroundReviews(groundId, page, limit);
    }

    @Override
    public void updateGround(UserPrincipal currentUser, String groundId, UpdateGroundRequest request) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        Ground ground = queryService.findGround(groundId);
        persistenceService.updateGround(user, ground, request);
        queryService.invalidateCache();
    }
}
