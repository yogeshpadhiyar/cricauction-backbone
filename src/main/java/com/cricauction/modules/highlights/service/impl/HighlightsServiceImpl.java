package com.cricauction.modules.highlights.service.impl;

import com.cricauction.modules.auth.entity.User;
import com.cricauction.modules.highlights.dto.request.GenerateHighlightRequest;
import com.cricauction.modules.highlights.dto.request.ShareHighlightRequest;
import com.cricauction.modules.highlights.dto.response.*;
import com.cricauction.modules.highlights.entity.MatchAiHighlight;
import com.cricauction.modules.highlights.service.HighlightsPersistenceService;
import com.cricauction.modules.highlights.service.HighlightsQueryService;
import com.cricauction.modules.highlights.service.HighlightsService;
import com.cricauction.modules.match.entity.Match;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class HighlightsServiceImpl implements HighlightsService {

    private final HighlightsQueryService queryService;
    private final HighlightsPersistenceService persistenceService;

    @Override
    public GenerateHighlightJobResponse generateMatchHighlight(UserPrincipal currentUser, String matchId, GenerateHighlightRequest request) {
        User organizer = queryService.findUser(String.valueOf(currentUser.getId()));
        Match match = queryService.findMatch(matchId);
        GenerateHighlightJobResponse response = persistenceService.generateMatchHighlight(organizer, match, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public MatchHighlightsListResponse getMatchHighlights(String matchId) {
        return queryService.getMatchHighlights(matchId);
    }

    @Override
    public ShareHighlightResponse shareHighlight(UserPrincipal currentUser, String highlightId, ShareHighlightRequest request) {
        User user = queryService.findUser(String.valueOf(currentUser.getId()));
        MatchAiHighlight highlight = queryService.findHighlight(highlightId);
        return persistenceService.shareHighlight(user, highlight, request);
    }

    @Override
    public PlayerShareCardResponse getPlayerShareCard(String userId, String matchId) {
        return queryService.getPlayerShareCard(userId, matchId);
    }

    @Override
    public TournamentHighlightsResponse getTournamentHighlights(String tournamentId) {
        return queryService.getTournamentHighlights(tournamentId);
    }
}
