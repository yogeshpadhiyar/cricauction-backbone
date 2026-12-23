package com.cricauction.modules.rainanddls.service.impl;

import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.rainanddls.dto.request.*;
import com.cricauction.modules.rainanddls.dto.response.*;
import com.cricauction.modules.rainanddls.service.RainAndDlsPersistenceService;
import com.cricauction.modules.rainanddls.service.RainAndDlsQueryService;
import com.cricauction.modules.rainanddls.service.RainAndDlsService;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RainAndDlsServiceImpl implements RainAndDlsService {

    private final RainAndDlsQueryService queryService;
    private final RainAndDlsPersistenceService persistenceService;

    @Override
    public LogInterruptionResponse logInterruption(UserPrincipal currentUser, String matchId, LogInterruptionRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        LogInterruptionResponse response = persistenceService.logInterruption(match, request);
        queryService.invalidateParScoreCache(match.getId());
        return response;
    }

    @Override
    public DlsCalculationResponse applyDlsRecalculation(UserPrincipal currentUser, String matchId, ApplyDlsRecalculationRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        DlsCalculationResponse response = persistenceService.applyDlsRecalculation(match, request);
        queryService.invalidateParScoreCache(match.getId());
        return response;
    }

    @Override
    public DlsParScoreResponse getDlsParScore(UserPrincipal currentUser, String matchId) {
        return queryService.getDlsParScore(matchId);
    }

    @Override
    public InitiateSuperOverResponse initiateSuperOver(UserPrincipal currentUser, String matchId, InitiateSuperOverRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        InitiateSuperOverResponse response = persistenceService.initiateSuperOver(match, request);
        queryService.invalidateParScoreCache(match.getId());
        return response;
    }

    @Override
    public RecordSuperOverDeliveryResponse recordSuperOverDelivery(UserPrincipal currentUser, String matchId, RecordSuperOverDeliveryRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        RecordSuperOverDeliveryResponse response = persistenceService.recordSuperOverDelivery(match, request);
        queryService.invalidateParScoreCache(match.getId());
        return response;
    }

    @Override
    public FinalizeSuperOverResponse finalizeSuperOver(UserPrincipal currentUser, String matchId) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        FinalizeSuperOverResponse response = persistenceService.finalizeSuperOver(match);
        queryService.invalidateParScoreCache(match.getId());
        return response;
    }
}
