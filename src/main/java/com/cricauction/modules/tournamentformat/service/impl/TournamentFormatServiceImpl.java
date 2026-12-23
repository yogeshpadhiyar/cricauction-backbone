package com.cricauction.modules.tournamentformat.service.impl;

import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.modules.tournamentformat.dto.request.*;
import com.cricauction.modules.tournamentformat.dto.response.*;
import com.cricauction.modules.tournamentformat.service.TournamentFormatPersistenceService;
import com.cricauction.modules.tournamentformat.service.TournamentFormatQueryService;
import com.cricauction.modules.tournamentformat.service.TournamentFormatService;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TournamentFormatServiceImpl implements TournamentFormatService {

    private final TournamentFormatQueryService queryService;
    private final TournamentFormatPersistenceService persistenceService;

    @Override
    public void configureStructure(UserPrincipal currentUser, String tournamentId, ConfigureStructureRequest request) {
        Tournament tourn = queryService.findTournament(tournamentId);
        queryService.validateOrganizer(tourn, currentUser);
        persistenceService.configureStructure(tourn, request);
        queryService.invalidateCache();
    }

    @Override
    public AutoGenerateFixturesResponse autoGenerateFixtures(UserPrincipal currentUser, String tournamentId, AutoGenerateFixturesRequest request) {
        Tournament tourn = queryService.findTournament(tournamentId);
        queryService.validateOrganizer(tourn, currentUser);
        AutoGenerateFixturesResponse response = persistenceService.autoGenerateFixtures(tourn, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public GroupStandingsResponse getGroupStandings(UserPrincipal currentUser, String tournamentId, String groupName) {
        return queryService.getGroupStandings(tournamentId, groupName);
    }

    @Override
    public NrrPredictorResponse predictNrrScenario(UserPrincipal currentUser, String tournamentId, NrrPredictorRequest request) {
        return queryService.predictNrrScenario(tournamentId, request);
    }

    @Override
    public PlayoffBracketResponse getPlayoffBracket(UserPrincipal currentUser, String tournamentId) {
        return queryService.getPlayoffBracket(tournamentId);
    }

    @Override
    public void advancePlayoff(UserPrincipal currentUser, String tournamentId, AdvancePlayoffRequest request) {
        Tournament tourn = queryService.findTournament(tournamentId);
        queryService.validateOrganizer(tourn, currentUser);
        persistenceService.advancePlayoff(tourn, request);
        queryService.invalidateCache();
    }

    @Override
    public void configureTieBreakerRules(UserPrincipal currentUser, String tournamentId, TieBreakerRulesRequest request) {
        Tournament tourn = queryService.findTournament(tournamentId);
        queryService.validateOrganizer(tourn, currentUser);
        persistenceService.configureTieBreakerRules(tourn, request);
        queryService.invalidateCache();
    }

    @Override
    public void recalculateStandings(UserPrincipal currentUser, String tournamentId) {
        Tournament tourn = queryService.findTournament(tournamentId);
        queryService.validateOrganizer(tourn, currentUser);
        persistenceService.recalculateStandings(tourn);
        queryService.invalidateCache();
    }
}
