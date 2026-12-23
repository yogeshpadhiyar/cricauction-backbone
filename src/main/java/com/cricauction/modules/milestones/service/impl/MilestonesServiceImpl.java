package com.cricauction.modules.milestones.service.impl;

import com.cricauction.modules.milestones.dto.response.*;
import com.cricauction.modules.milestones.service.MilestonesPersistenceService;
import com.cricauction.modules.milestones.service.MilestonesQueryService;
import com.cricauction.modules.milestones.service.MilestonesService;
import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MilestonesServiceImpl implements MilestonesService {

    private final MilestonesQueryService queryService;
    private final MilestonesPersistenceService persistenceService;

    @Override
    public BoundaryTrackerResponse getBoundaryTracker(UserPrincipal currentUser, String tournamentId) {
        return queryService.getBoundaryTracker(tournamentId);
    }

    @Override
    public List<TopScorerResponse> getTopScorers(UserPrincipal currentUser, String tournamentId) {
        return queryService.getTopScorers(tournamentId);
    }

    @Override
    public List<TopBowlerResponse> getTopBowlers(UserPrincipal currentUser, String tournamentId) {
        return queryService.getTopBowlers(tournamentId);
    }

    @Override
    public List<MaximumSixesResponse> getMaximumSixes(UserPrincipal currentUser, String tournamentId) {
        return queryService.getMaximumSixes(tournamentId);
    }

    @Override
    public FinalAwardsResponse getFinalAwards(UserPrincipal currentUser, String tournamentId) {
        return queryService.getFinalAwards(tournamentId);
    }

    @Override
    public void refreshMilestonesAndAwards(String tournamentId) {
        Tournament tourn = queryService.findTournament(tournamentId);
        persistenceService.refreshMilestonesAndAwards(tourn);
        queryService.invalidateCache();
    }
}
