package com.cricauction.modules.scoring.service.impl;

import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.scoring.dto.request.*;
import com.cricauction.modules.scoring.dto.response.*;
import com.cricauction.modules.scoring.service.ScoringBroadcaster;
import com.cricauction.modules.scoring.service.ScoringPersistenceService;
import com.cricauction.modules.scoring.service.ScoringQueryService;
import com.cricauction.modules.scoring.service.ScoringService;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScoringServiceImpl implements ScoringService {

    private final ScoringQueryService queryService;
    private final ScoringPersistenceService persistenceService;
    private final ScoringBroadcaster broadcaster;

    @Override
    public RecordDeliveryResponse recordDelivery(UserPrincipal currentUser, String matchId, RecordDeliveryRequest request) {
        // Step 1: Read phase & authorization on Read Replica
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        // Step 2: Micro-write on Master DB with advisory lock
        RecordDeliveryResponse response = persistenceService.recordDelivery(match, request);

        // Step 3: Cache invalidation & WebSocket Broadcast
        queryService.invalidateLiveStateCache(match.getId());
        broadcaster.broadcastScoringEvent(match.getPublicId(), "MATCH_BALL_LOGGED", response);

        return response;
    }

    @Override
    public RecordWicketResponse recordWicket(UserPrincipal currentUser, String matchId, RecordWicketRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        RecordWicketResponse response = persistenceService.recordWicket(match, request);

        queryService.invalidateLiveStateCache(match.getId());
        broadcaster.broadcastScoringEvent(match.getPublicId(), "MATCH_WICKET_FALL", response);

        return response;
    }

    @Override
    public UndoDeliveryResponse undoDelivery(UserPrincipal currentUser, String matchId) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        UndoDeliveryResponse response = persistenceService.undoDelivery(match);

        queryService.invalidateLiveStateCache(match.getId());
        broadcaster.broadcastScoringEvent(match.getPublicId(), "MATCH_DELIVERY_UNDONE", response);

        return response;
    }

    @Override
    public void editDelivery(UserPrincipal currentUser, String matchId, String deliveryId, EditHistoricalDeliveryRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        persistenceService.editDelivery(match, deliveryId, request);
        queryService.invalidateLiveStateCache(match.getId());
        broadcaster.broadcastScoringEvent(match.getPublicId(), "MATCH_DELIVERY_EDITED", deliveryId);
    }

    @Override
    public CompleteOverResponse completeOver(UserPrincipal currentUser, String matchId, CompleteOverRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        CompleteOverResponse response = persistenceService.completeOver(match, request);

        queryService.invalidateLiveStateCache(match.getId());
        broadcaster.broadcastScoringEvent(match.getPublicId(), "MATCH_OVER_END", response);

        return response;
    }

    @Override
    public RetireBatsmanResponse retireBatsman(UserPrincipal currentUser, String matchId, RetireBatsmanRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        RetireBatsmanResponse response = persistenceService.retireBatsman(match, request);

        queryService.invalidateLiveStateCache(match.getId());
        broadcaster.broadcastScoringEvent(match.getPublicId(), "MATCH_BATSMAN_RETIRED", response);

        return response;
    }

    @Override
    public void addCommentary(UserPrincipal currentUser, String matchId, String deliveryId, AddCommentaryNoteRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        persistenceService.addCommentary(match, deliveryId, request);
        queryService.invalidateLiveStateCache(match.getId());
        broadcaster.broadcastScoringEvent(match.getPublicId(), "MATCH_COMMENTARY_ADDED", deliveryId);
    }

    @Override
    public ConcludeInningsResponse concludeInnings(UserPrincipal currentUser, String matchId, Integer inningsNumber, ConcludeInningsRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        ConcludeInningsResponse response = persistenceService.concludeInnings(match, inningsNumber, request);

        queryService.invalidateLiveStateCache(match.getId());
        broadcaster.broadcastScoringEvent(match.getPublicId(), "MATCH_INNINGS_CONCLUDED", response);

        return response;
    }

    @Override
    public FinalizeMatchResponse finalizeMatch(UserPrincipal currentUser, String matchId, FinalizeMatchRequest request) {
        Match match = queryService.findMatch(matchId);
        queryService.validateScorerOrOrganizer(match, currentUser);

        FinalizeMatchResponse response = persistenceService.finalizeMatch(match, request);

        queryService.invalidateLiveStateCache(match.getId());
        broadcaster.broadcastScoringEvent(match.getPublicId(), "MATCH_RESULT_DECLARED", response);

        return response;
    }

    @Override
    public LiveMatchStateResponse getLiveMatchState(UserPrincipal currentUser, String matchId) {
        return queryService.getLiveMatchState(matchId);
    }
}
