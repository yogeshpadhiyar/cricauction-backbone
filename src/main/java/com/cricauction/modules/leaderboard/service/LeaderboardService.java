package com.cricauction.modules.leaderboard.service;

import com.cricauction.modules.leaderboard.dto.response.*;
import com.cricauction.security.UserPrincipal;

public interface LeaderboardService {

    /**
     * API 87: Get Player Batting Leaderboard
     */
    BattingLeaderboardResponse getBattingLeaderboard(UserPrincipal currentUser, String scope, String city, String state, String format, String period, int page, int limit);

    /**
     * API 88: Get Player Bowling Leaderboard
     */
    BowlingLeaderboardResponse getBowlingLeaderboard(UserPrincipal currentUser, String scope, String city, String format, String period, int page, int limit);

    /**
     * API 89: Get Overall MVP Leaderboard
     */
    MvpLeaderboardResponse getMvpLeaderboard(UserPrincipal currentUser, String scope, String city, String period, int page, int limit);

    /**
     * API 90: Get Team Tournament Leaderboard
     */
    TeamLeaderboardResponse getTeamLeaderboard(UserPrincipal currentUser, String scope, String city, String period, int page, int limit);

    /**
     * API 91: Get Auction Price Leaderboard (Top Sold Players)
     */
    AuctionLeaderboardResponse getAuctionLeaderboard(UserPrincipal currentUser, String scope, String city, String period, int page, int limit);

    /**
     * Helper to snapshot leaderboards during cron/mutation
     */
    void recordLeaderboardSnapshot(String type, String scope, String scopeValue, String period, String format, String dataJson, int totalCount);
}
