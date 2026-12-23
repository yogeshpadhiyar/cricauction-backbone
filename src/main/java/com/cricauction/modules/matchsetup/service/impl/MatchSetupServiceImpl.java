package com.cricauction.modules.matchsetup.service.impl;

import com.cricauction.common.exception.BadRequestException;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.matchsetup.dto.request.*;
import com.cricauction.modules.matchsetup.dto.response.*;
import com.cricauction.modules.matchsetup.service.MatchSetupPersistenceService;
import com.cricauction.modules.matchsetup.service.MatchSetupQueryService;
import com.cricauction.modules.matchsetup.service.MatchSetupService;
import com.cricauction.modules.team.entity.Team;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MatchSetupServiceImpl implements MatchSetupService {

    private final MatchSetupQueryService queryService;
    private final MatchSetupPersistenceService persistenceService;

    @Override
    public SubmitLineupResponse submitLineup(UserPrincipal currentUser, String matchId, String teamId, SubmitLineupRequest request) {
        // Step 1: Read phase & authorization on Read Replica
        Match match = queryService.findMatch(matchId);
        queryService.validateMatchNotCompleted(match);
        Team team = queryService.findTeam(match, teamId);
        queryService.validateOrganizerOrCaptain(match, team, currentUser);

        // Step 2: Micro-write on Master DB pool with advisory lock
        SubmitLineupResponse response = persistenceService.submitLineup(match, team, request);

        // Step 3: Invalidate cache
        queryService.invalidateSummaryCache(match.getId());
        return response;
    }

    @Override
    public GuestPlayerResponse addGuestPlayer(UserPrincipal currentUser, String matchId, String teamId, AddGuestPlayerRequest request) {
        // Step 1: Read phase & authorization on Read Replica
        Match match = queryService.findMatch(matchId);
        queryService.validateMatchNotCompleted(match);
        Team team = queryService.findTeam(match, teamId);
        queryService.validateOrganizerOrCaptain(match, team, currentUser);

        // Step 2: Micro-write on Master DB pool
        GuestPlayerResponse response = persistenceService.addGuestPlayer(match, team, request);

        // Step 3: Invalidate cache
        queryService.invalidateSummaryCache(match.getId());
        return response;
    }

    @Override
    public TossFlipResponse triggerToss(UserPrincipal currentUser, String matchId, TriggerTossRequest request) {
        // Step 1: Read phase & authorization on Read Replica
        Match match = queryService.findMatch(matchId);
        queryService.validateMatchNotCompleted(match);
        Team callingTeam = queryService.findTeam(match, request.getCallingTeamId());
        queryService.validateOrganizerOrScorer(match, currentUser);

        // Step 2: Micro-write on Master DB pool with advisory lock
        TossFlipResponse response = persistenceService.triggerToss(match, callingTeam, request);

        // Step 3: Invalidate cache
        queryService.invalidateSummaryCache(match.getId());
        return response;
    }

    @Override
    public RecordTossDecisionResponse recordTossDecision(UserPrincipal currentUser, String matchId, RecordTossDecisionRequest request) {
        // Step 1: Read phase & authorization on Read Replica
        Match match = queryService.findMatch(matchId);
        queryService.validateMatchNotCompleted(match);
        Team winnerTeam = queryService.findTeam(match, request.getTossWinnerTeamId());
        queryService.validateOrganizerOrScorer(match, currentUser);

        // Step 2: Micro-write on Master DB pool with advisory lock
        RecordTossDecisionResponse response = persistenceService.recordTossDecision(match, winnerTeam, request);

        // Step 3: Invalidate cache
        queryService.invalidateSummaryCache(match.getId());
        return response;
    }

    @Override
    public MatchRulesResponse configureMatchRules(UserPrincipal currentUser, String matchId, ConfigureMatchRulesRequest request) {
        // Step 1: Read phase & authorization on Read Replica
        Match match = queryService.findMatch(matchId);
        queryService.validateMatchNotCompleted(match);
        queryService.validateOrganizerOrScorer(match, currentUser);

        // Step 2: Micro-write on Master DB pool with advisory lock
        MatchRulesResponse response = persistenceService.configureMatchRules(match, request);

        // Step 3: Invalidate cache
        queryService.invalidateSummaryCache(match.getId());
        return response;
    }

    @Override
    public StartInningsResponse startInnings(UserPrincipal currentUser, String matchId, StartInningsRequest request) {
        // Step 1: Read phase & authorization on Read Replica
        Match match = queryService.findMatch(matchId);
        queryService.validateMatchNotCompleted(match);
        Team battingTeam = queryService.findTeam(match, request.getBattingTeamId());
        Team bowlingTeam = queryService.findTeam(match, request.getBowlingTeamId());

        if (battingTeam.getId().equals(bowlingTeam.getId())) {
            throw new BadRequestException("INVALID_TEAMS", "Batting and bowling teams cannot be the same.");
        }

        queryService.validateOrganizerOrScorer(match, currentUser);

        String strikerName = queryService.resolvePlayerName(match.getId(), battingTeam.getId(), request.getStrikerPlayerId());
        String nonStrikerName = queryService.resolvePlayerName(match.getId(), battingTeam.getId(), request.getNonStrikerPlayerId());
        String bowlerName = queryService.resolvePlayerName(match.getId(), bowlingTeam.getId(), request.getOpeningBowlerPlayerId());

        // Step 2: Micro-write on Master DB pool with advisory lock
        StartInningsResponse response = persistenceService.startInnings(
                match, battingTeam, bowlingTeam, request, strikerName, nonStrikerName, bowlerName
        );

        // Step 3: Invalidate cache
        queryService.invalidateSummaryCache(match.getId());
        return response;
    }

    @Override
    public SubstitutePlayerResponse substitutePlayer(UserPrincipal currentUser, String matchId, SubstitutePlayerRequest request) {
        // Step 1: Read phase & authorization on Read Replica
        Match match = queryService.findMatch(matchId);
        queryService.validateMatchNotCompleted(match);
        Team team = queryService.findTeam(match, request.getTeamId());
        queryService.validateOrganizerOrCaptain(match, team, currentUser);

        // Step 2: Micro-write on Master DB pool with advisory lock
        SubstitutePlayerResponse response = persistenceService.substitutePlayer(match, team, request);

        // Step 3: Invalidate cache
        queryService.invalidateSummaryCache(match.getId());
        return response;
    }

    @Override
    public PreMatchSummaryResponse getPreMatchSummary(UserPrincipal currentUser, String matchId) {
        return queryService.getPreMatchSummary(matchId);
    }
}
