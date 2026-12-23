package com.cricauction.modules.badges.service;

import com.cricauction.modules.badges.dto.request.*;
import com.cricauction.modules.badges.dto.response.*;
import com.cricauction.security.UserPrincipal;

import java.util.List;

public interface BadgesService {

    /**
     * API 81: List All Available Badges
     */
    List<BadgeDto> listBadges(String category);

    /**
     * API 82: Get My Earned Badges
     */
    UserBadgesResponse getMyBadges(UserPrincipal currentUser);

    /**
     * API 83: Get Another User's Badges
     */
    UserBadgesResponse getUserBadges(UserPrincipal currentUser, String userId);

    /**
     * API 84: Set Badge Showcase (Pin Badges to Profile)
     */
    ShowcaseUpdateResponse setShowcase(UserPrincipal currentUser, SetBadgeShowcaseRequest request);

    /**
     * API 85: Trigger Badge Evaluation (Internal / Event-Driven)
     */
    EvaluateBadgeResponse evaluateAndAward(EvaluateBadgeRequest request);

    /**
     * API 86: Get Awards (Leaderboard-Based Recognition)
     */
    AwardsResponse getAwards(UserPrincipal currentUser, String period, String scope, String city);
}
