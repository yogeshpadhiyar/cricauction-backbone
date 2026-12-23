package com.cricauction.modules.ground.service;

import com.cricauction.modules.ground.dto.request.CreateGroundRequest;
import com.cricauction.modules.ground.dto.request.CreateGroundReviewRequest;
import com.cricauction.modules.ground.dto.request.UpdateGroundRequest;
import com.cricauction.modules.ground.dto.response.*;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.security.UserPrincipal;

import java.util.List;

public interface GroundService {

    CreateGroundResponse registerGround(UserPrincipal currentUser, CreateGroundRequest request);

    PagedDataResponse<GroundItemResponse> searchGrounds(
            String city, String pitchType, String format, String facilities, int page, int limit);

    GroundDetailResponse getGroundDetails(String groundId);

    UploadGroundPhotosResponse uploadPhotos(UserPrincipal currentUser, String groundId, List<String> photoUrls);

    CreateGroundReviewResponse rateAndReviewGround(UserPrincipal currentUser, String groundId, CreateGroundReviewRequest request);

    GroundReviewsListResponse getGroundReviews(String groundId, int page, int limit);

    void updateGround(UserPrincipal currentUser, String groundId, UpdateGroundRequest request);
}
