package com.cricauction.modules.matchsetup.service;

import com.cricauction.modules.matchsetup.dto.request.*;
import com.cricauction.modules.matchsetup.dto.response.*;
import com.cricauction.security.UserPrincipal;

public interface MatchSetupService {

    /**
     * API 148: Submit Team Playing XI & Substitutes
     */
    SubmitLineupResponse submitLineup(UserPrincipal currentUser, String matchId, String teamId, SubmitLineupRequest request);

    /**
     * API 149: Add Guest / Unregistered Player to Match Lineup
     */
    GuestPlayerResponse addGuestPlayer(UserPrincipal currentUser, String matchId, String teamId, AddGuestPlayerRequest request);

    /**
     * API 150: Trigger Virtual Coin Toss
     */
    TossFlipResponse triggerToss(UserPrincipal currentUser, String matchId, TriggerTossRequest request);

    /**
     * API 151: Record Toss Decision & Conditions
     */
    RecordTossDecisionResponse recordTossDecision(UserPrincipal currentUser, String matchId, RecordTossDecisionRequest request);

    /**
     * API 152: Configure Custom Match Rules & Overs Limit
     */
    MatchRulesResponse configureMatchRules(UserPrincipal currentUser, String matchId, ConfigureMatchRulesRequest request);

    /**
     * API 153: Initialize Match Innings (Opening Players)
     */
    StartInningsResponse startInnings(UserPrincipal currentUser, String matchId, StartInningsRequest request);

    /**
     * API 154: Substitute Player During Live Match
     */
    SubstitutePlayerResponse substitutePlayer(UserPrincipal currentUser, String matchId, SubstitutePlayerRequest request);

    /**
     * API 155: Get Pre-Match Lineup & Toss Summary
     */
    PreMatchSummaryResponse getPreMatchSummary(UserPrincipal currentUser, String matchId);
}
