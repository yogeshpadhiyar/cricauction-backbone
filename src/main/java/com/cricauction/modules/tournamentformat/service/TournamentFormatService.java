package com.cricauction.modules.tournamentformat.service;

import com.cricauction.modules.tournamentformat.dto.request.*;
import com.cricauction.modules.tournamentformat.dto.response.*;
import com.cricauction.security.UserPrincipal;

public interface TournamentFormatService {

    /**
     * API 187: Configure Multi-Stage Tournament Structure
     */
    void configureStructure(UserPrincipal currentUser, String tournamentId, ConfigureStructureRequest request);

    /**
     * API 188: Generate Automated Tournament Schedule (Fixtures Generator)
     */
    AutoGenerateFixturesResponse autoGenerateFixtures(UserPrincipal currentUser, String tournamentId, AutoGenerateFixturesRequest request);

    /**
     * API 189: Get Group-Wise Standings & Advanced NRR Breakdown
     */
    GroupStandingsResponse getGroupStandings(UserPrincipal currentUser, String tournamentId, String groupName);

    /**
     * API 190: Calculate "What If" NRR Scenario (Qualification Predictor)
     */
    NrrPredictorResponse predictNrrScenario(UserPrincipal currentUser, String tournamentId, NrrPredictorRequest request);

    /**
     * API 191: Get Interactive Tournament Playoff Bracket Tree
     */
    PlayoffBracketResponse getPlayoffBracket(UserPrincipal currentUser, String tournamentId);

    /**
     * API 192: Advance Playoff Winner to Next Bracket Slot
     */
    void advancePlayoff(UserPrincipal currentUser, String tournamentId, AdvancePlayoffRequest request);

    /**
     * API 193: Configure Custom Tie-Breaker Priority Order
     */
    void configureTieBreakerRules(UserPrincipal currentUser, String tournamentId, TieBreakerRulesRequest request);

    /**
     * API 194: Recalculate Tournament Points Table
     */
    void recalculateStandings(UserPrincipal currentUser, String tournamentId);
}
