package com.cricauction.modules.streaming.service.impl;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.social.dto.response.PagedDataResponse;
import com.cricauction.modules.streaming.dto.request.StartStreamRequest;
import com.cricauction.modules.streaming.dto.response.*;
import com.cricauction.modules.streaming.service.StreamingPersistenceService;
import com.cricauction.modules.streaming.service.StreamingQueryService;
import com.cricauction.modules.streaming.service.StreamingService;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class StreamingServiceImpl implements StreamingService {

    private final StreamingQueryService queryService;
    private final StreamingPersistenceService persistenceService;

    @Override
    public StartStreamResponse startStream(UserPrincipal currentUser, String matchId, StartStreamRequest request) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        Match match = queryService.findMatch(matchId);
        StartStreamResponse response = persistenceService.startStream(user, match, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public StreamDetailResponse getLiveStreamDetails(String matchId) {
        return queryService.getLiveStreamDetails(matchId);
    }

    @Override
    public EndStreamResponse endStream(UserPrincipal currentUser, String matchId) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        Match match = queryService.findMatch(matchId);
        EndStreamResponse response = persistenceService.endStream(user, match);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public PagedDataResponse<StreamItemResponse> searchStreams(String status, String city, int page, int limit) {
        return queryService.searchStreams(status, city, page, limit);
    }

    @Override
    public StreamVodResponse getStreamVod(String streamId) {
        return queryService.getStreamVod(streamId);
    }
}
