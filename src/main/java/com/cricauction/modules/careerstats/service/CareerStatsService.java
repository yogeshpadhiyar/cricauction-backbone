package com.cricauction.modules.careerstats.service;

import com.cricauction.modules.careerstats.dto.response.*;
import com.cricauction.security.UserPrincipal;

import java.math.BigDecimal;

public interface CareerStatsService {

    /**
     * API 73: Get Player Career Batting Statistics
     */
    PlayerBattingStatsResponse getBattingStats(UserPrincipal currentUser, String userId, String period, String format);

    /**
     * API 74: Get Player Career Bowling Statistics
     */
    PlayerBowlingStatsResponse getBowlingStats(UserPrincipal currentUser, String userId, String period, String format);

    /**
     * API 75: Get Player Career Fielding Statistics
     */
    PlayerFieldingStatsResponse getFieldingStats(UserPrincipal currentUser, String userId);

    /**
     * API 76: Get Player MVP Points & Ranking
     */
    PlayerMvpResponse getMvpStats(UserPrincipal currentUser, String userId, String scope, String city);

    /**
     * API 77: Get Player Match-by-Match Performance History
     */
    PlayerMatchHistoryResponse getMatchHistory(UserPrincipal currentUser, String userId, int page, int limit, String format);

    /**
     * API 78: Get Player CricInsights — Form & Trend Analysis
     */
    PlayerInsightsResponse getPlayerInsights(UserPrincipal currentUser, String userId, String period);

    /**
     * API 79: Get Player's Tournament Participation History
     */
    PlayerTournamentsResponse getPlayerTournaments(UserPrincipal currentUser, String userId, int page, int limit);

    /**
     * API 80: Get Scorecard Sharing Card (Milestone Graphic)
     */
    ShareCardResponse getShareCard(UserPrincipal currentUser, String userId, String matchId);

    /**
     * Helper to mutate stats during benchmark/match completion
     */
    void recordBattingPerformance(Long userId, String format, int runs, int balls, int fours, int sixes, boolean isNotOut);
    void recordBowlingPerformance(Long userId, String format, BigDecimal overs, int maidens, int runs, int wickets);
}
