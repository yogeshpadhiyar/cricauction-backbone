package com.cricauction.modules.analytics.service.impl;

import com.cricauction.modules.analytics.dto.response.*;
import com.cricauction.modules.analytics.service.AnalyticsPersistenceService;
import com.cricauction.modules.analytics.service.AnalyticsQueryService;
import com.cricauction.modules.analytics.service.AnalyticsService;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsServiceImpl implements AnalyticsService {

    private final AnalyticsQueryService queryService;
    private final AnalyticsPersistenceService persistenceService;

    @Override
    public ManhattanResponse getManhattan(UserPrincipal currentUser, String matchId) {
        return queryService.getManhattan(matchId);
    }

    @Override
    public WormResponse getWorm(UserPrincipal currentUser, String matchId) {
        return queryService.getWorm(matchId);
    }

    @Override
    public WagonWheelResponse getWagonWheel(UserPrincipal currentUser, String matchId, String playerId, Integer innings) {
        return queryService.getWagonWheel(matchId, playerId, innings);
    }

    @Override
    public PitchMapResponse getPitchMap(UserPrincipal currentUser, String matchId, String bowlerId) {
        return queryService.getPitchMap(matchId, bowlerId);
    }

    @Override
    public PartnershipsAnalyticsResponse getPartnerships(UserPrincipal currentUser, String matchId) {
        return queryService.getPartnerships(matchId);
    }

    @Override
    public HeadToHeadResponse getHeadToHead(UserPrincipal currentUser, String team1Id, String team2Id) {
        return queryService.getHeadToHead(team1Id, team2Id);
    }

    @Override
    public FaceOffResponse getFaceOff(UserPrincipal currentUser, String batsmanId, String bowlerId) {
        return queryService.getFaceOff(batsmanId, bowlerId);
    }

    @Override
    public MvpPointsResponse getMvpPoints(UserPrincipal currentUser, String matchId) {
        return queryService.getMvpPoints(matchId);
    }

    @Override
    public void refreshMvpPoints(String matchId) {
        Match match = queryService.findMatch(matchId);
        persistenceService.computeAndPersistMvpPoints(match);
    }
}
