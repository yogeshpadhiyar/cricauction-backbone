package com.cricauction.modules.analytics.service;

import com.cricauction.modules.analytics.dto.response.*;
import com.cricauction.security.UserPrincipal;

public interface AnalyticsService {

    /**
     * API 172: Get Match Manhattan Graph (Over-by-Over Runs)
     */
    ManhattanResponse getManhattan(UserPrincipal currentUser, String matchId);

    /**
     * API 173: Get Match Worm Graph (Comparative Cumulative Progression)
     */
    WormResponse getWorm(UserPrincipal currentUser, String matchId);

    /**
     * API 174: Get Match Wagon Wheel (Field Scoring Zones)
     */
    WagonWheelResponse getWagonWheel(UserPrincipal currentUser, String matchId, String playerId, Integer innings);

    /**
     * API 175: Get Pitch Delivery Map (Bowler Pitching Lengths)
     */
    PitchMapResponse getPitchMap(UserPrincipal currentUser, String matchId, String bowlerId);

    /**
     * API 176: Get Match Partnerships Breakdown
     */
    PartnershipsAnalyticsResponse getPartnerships(UserPrincipal currentUser, String matchId);

    /**
     * API 177: Get Head-to-Head (H2H) Team Matchup
     */
    HeadToHeadResponse getHeadToHead(UserPrincipal currentUser, String team1Id, String team2Id);

    /**
     * API 178: Get Batter vs Bowler Matchup Face-Off
     */
    FaceOffResponse getFaceOff(UserPrincipal currentUser, String batsmanId, String bowlerId);

    /**
     * API 179: Get Real-Time Match MVP Points Breakdown
     */
    MvpPointsResponse getMvpPoints(UserPrincipal currentUser, String matchId);

    /**
     * Compute and persist MVP points for match
     */
    void refreshMvpPoints(String matchId);
}
