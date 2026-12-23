package com.cricauction.modules.streaming.service;

import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.modules.streaming.dto.request.StartStreamRequest;
import com.cricauction.modules.streaming.dto.response.*;
import com.cricauction.security.UserPrincipal;

public interface StreamingService {

    StartStreamResponse startStream(UserPrincipal currentUser, String matchId, StartStreamRequest request);

    StreamDetailResponse getLiveStreamDetails(String matchId);

    EndStreamResponse endStream(UserPrincipal currentUser, String matchId);

    PagedDataResponse<StreamItemResponse> searchStreams(String status, String city, int page, int limit);

    StreamVodResponse getStreamVod(String streamId);
}
