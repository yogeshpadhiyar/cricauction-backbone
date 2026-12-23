package com.cricauction.modules.careerstats.service.impl;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.careerstats.dto.response.*;
import com.cricauction.modules.careerstats.service.CareerStatsPersistenceService;
import com.cricauction.modules.careerstats.service.CareerStatsQueryService;
import com.cricauction.modules.careerstats.service.CareerStatsService;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class CareerStatsServiceImpl implements CareerStatsService {

    private final CareerStatsQueryService queryService;
    private final CareerStatsPersistenceService persistenceService;

    @Override
    public PlayerBattingStatsResponse getBattingStats(UserPrincipal currentUser, String userId, String period, String format) {
        return queryService.getBattingStats(userId, period, format);
    }

    @Override
    public PlayerBowlingStatsResponse getBowlingStats(UserPrincipal currentUser, String userId, String period, String format) {
        return queryService.getBowlingStats(userId, period, format);
    }

    @Override
    public PlayerFieldingStatsResponse getFieldingStats(UserPrincipal currentUser, String userId) {
        return queryService.getFieldingStats(userId);
    }

    @Override
    public PlayerMvpResponse getMvpStats(UserPrincipal currentUser, String userId, String scope, String city) {
        return queryService.getMvpStats(userId, scope, city);
    }

    @Override
    public PlayerMatchHistoryResponse getMatchHistory(UserPrincipal currentUser, String userId, int page, int limit, String format) {
        return queryService.getMatchHistory(userId, page, limit, format);
    }

    @Override
    public PlayerInsightsResponse getPlayerInsights(UserPrincipal currentUser, String userId, String period) {
        return queryService.getPlayerInsights(userId, period);
    }

    @Override
    public PlayerTournamentsResponse getPlayerTournaments(UserPrincipal currentUser, String userId, int page, int limit) {
        return queryService.getPlayerTournaments(userId, page, limit);
    }

    @Override
    public ShareCardResponse getShareCard(UserPrincipal currentUser, String userId, String matchId) {
        return queryService.getShareCard(userId, matchId);
    }

    @Override
    public void recordBattingPerformance(Long userId, String format, int runs, int balls, int fours, int sixes, boolean isNotOut) {
        User user = queryService.findUser(String.valueOf(userId));
        persistenceService.recordBattingPerformance(user, format, runs, balls, fours, sixes, isNotOut);
        queryService.invalidateCache();
    }

    @Override
    public void recordBowlingPerformance(Long userId, String format, BigDecimal overs, int maidens, int runs, int wickets) {
        User user = queryService.findUser(String.valueOf(userId));
        persistenceService.recordBowlingPerformance(user, format, overs, maidens, runs, wickets);
        queryService.invalidateCache();
    }
}
