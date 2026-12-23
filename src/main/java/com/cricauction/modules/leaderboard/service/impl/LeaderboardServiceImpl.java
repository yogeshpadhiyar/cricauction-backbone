package com.cricauction.modules.leaderboard.service.impl;

import com.cricauction.modules.leaderboard.dto.response.*;
import com.cricauction.modules.leaderboard.service.LeaderboardPersistenceService;
import com.cricauction.modules.leaderboard.service.LeaderboardQueryService;
import com.cricauction.modules.leaderboard.service.LeaderboardService;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeaderboardServiceImpl implements LeaderboardService {

    private final LeaderboardQueryService queryService;
    private final LeaderboardPersistenceService persistenceService;

    @Override
    public BattingLeaderboardResponse getBattingLeaderboard(UserPrincipal currentUser, String scope, String city, String state, String format, String period, int page, int limit) {
        return queryService.getBattingLeaderboard(currentUser, scope, city, state, format, period, page, limit);
    }

    @Override
    public BowlingLeaderboardResponse getBowlingLeaderboard(UserPrincipal currentUser, String scope, String city, String format, String period, int page, int limit) {
        return queryService.getBowlingLeaderboard(currentUser, scope, city, format, period, page, limit);
    }

    @Override
    public MvpLeaderboardResponse getMvpLeaderboard(UserPrincipal currentUser, String scope, String city, String period, int page, int limit) {
        return queryService.getMvpLeaderboard(currentUser, scope, city, period, page, limit);
    }

    @Override
    public TeamLeaderboardResponse getTeamLeaderboard(UserPrincipal currentUser, String scope, String city, String period, int page, int limit) {
        return queryService.getTeamLeaderboard(currentUser, scope, city, period, page, limit);
    }

    @Override
    public AuctionLeaderboardResponse getAuctionLeaderboard(UserPrincipal currentUser, String scope, String city, String period, int page, int limit) {
        return queryService.getAuctionLeaderboard(currentUser, scope, city, period, page, limit);
    }

    @Override
    public void recordLeaderboardSnapshot(String type, String scope, String scopeValue, String period, String format, String dataJson, int totalCount) {
        persistenceService.recordLeaderboardSnapshot(type, scope, scopeValue, period, format, dataJson, totalCount);
        queryService.invalidateCache();
    }
}
