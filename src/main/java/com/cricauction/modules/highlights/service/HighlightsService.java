package com.cricauction.modules.highlights.service;

import com.cricauction.modules.highlights.dto.request.GenerateHighlightRequest;
import com.cricauction.modules.highlights.dto.request.ShareHighlightRequest;
import com.cricauction.modules.highlights.dto.response.*;
import com.cricauction.security.UserPrincipal;

public interface HighlightsService {

    GenerateHighlightJobResponse generateMatchHighlight(UserPrincipal currentUser, String matchId, GenerateHighlightRequest request);

    MatchHighlightsListResponse getMatchHighlights(String matchId);

    ShareHighlightResponse shareHighlight(UserPrincipal currentUser, String highlightId, ShareHighlightRequest request);

    PlayerShareCardResponse getPlayerShareCard(String userId, String matchId);

    TournamentHighlightsResponse getTournamentHighlights(String tournamentId);
}
