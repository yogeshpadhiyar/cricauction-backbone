package com.cricauction.modules.milestones.service;

import com.cricauction.modules.milestones.dto.response.*;
import com.cricauction.security.UserPrincipal;

import java.util.List;

public interface MilestonesService {

    /**
     * API 195: Get Tournament Boundary & Ball Milestone Tracker
     */
    BoundaryTrackerResponse getBoundaryTracker(UserPrincipal currentUser, String tournamentId);

    /**
     * API 196: Get Tournament Top Run Scorers (Orange Cap Race)
     */
    List<TopScorerResponse> getTopScorers(UserPrincipal currentUser, String tournamentId);

    /**
     * API 197: Get Tournament Top Wicket Takers (Purple Cap Race)
     */
    List<TopBowlerResponse> getTopBowlers(UserPrincipal currentUser, String tournamentId);

    /**
     * API 198: Get Maximum Sixes Leaderboard
     */
    List<MaximumSixesResponse> getMaximumSixes(UserPrincipal currentUser, String tournamentId);

    /**
     * API 199: Get Final Tournament Awards Summary
     */
    FinalAwardsResponse getFinalAwards(UserPrincipal currentUser, String tournamentId);

    /**
     * Recalculate and persist aggregate milestones & awards
     */
    void refreshMilestonesAndAwards(String tournamentId);
}
