package com.cricauction.modules.whitelabel.service.impl;

import com.cricauction.modules.match.entity.Match;
import com.cricauction.modules.tournament.entity.Tournament;
import com.cricauction.modules.whitelabel.dto.request.*;
import com.cricauction.modules.whitelabel.dto.response.*;
import com.cricauction.modules.whitelabel.service.WhiteLabelPersistenceService;
import com.cricauction.modules.whitelabel.service.WhiteLabelQueryService;
import com.cricauction.modules.whitelabel.service.WhiteLabelService;
import com.cricauction.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class WhiteLabelServiceImpl implements WhiteLabelService {

    private final WhiteLabelQueryService queryService;
    private final WhiteLabelPersistenceService persistenceService;

    @Override
    public ConfigureWhiteLabelResponse configureWhiteLabel(UserPrincipal currentUser, String tournamentId, ConfigureWhiteLabelRequest request) {
        Tournament tourn = queryService.findTournament(tournamentId);
        queryService.validateOrganizer(tourn, currentUser);
        ConfigureWhiteLabelResponse response = persistenceService.configureWhiteLabel(tourn, request);
        queryService.invalidateCache();
        return response;
    }

    @Override
    public BroadcastOverlayConfigResponse getOverlayConfig(UserPrincipal currentUser, String matchId) {
        return queryService.getOverlayConfig(matchId);
    }

    @Override
    public EmbedWidgetResponse getEmbedWidget(UserPrincipal currentUser, String tournamentId, String theme, String width) {
        return queryService.getEmbedWidget(tournamentId, theme, width);
    }

    @Override
    public void triggerBroadcastGraphic(UserPrincipal currentUser, String matchId, TriggerGraphicRequest request) {
        Match match = queryService.findMatch(matchId);
        persistenceService.triggerBroadcastGraphic(match, request);
        queryService.invalidateCache();
    }

    @Override
    public MatchPdfExportResponse exportMatchPdf(UserPrincipal currentUser, String matchId) {
        return queryService.exportMatchPdf(matchId);
    }

    @Override
    public TournamentBookletPdfResponse exportTournamentBookletPdf(UserPrincipal currentUser, String tournamentId) {
        return queryService.exportTournamentBookletPdf(tournamentId);
    }
}
