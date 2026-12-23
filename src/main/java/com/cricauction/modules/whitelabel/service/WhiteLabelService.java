package com.cricauction.modules.whitelabel.service;

import com.cricauction.modules.whitelabel.dto.request.*;
import com.cricauction.modules.whitelabel.dto.response.*;
import com.cricauction.security.UserPrincipal;

public interface WhiteLabelService {

    /**
     * API 218: Configure White-Label Tournament App Branding
     */
    ConfigureWhiteLabelResponse configureWhiteLabel(UserPrincipal currentUser, String tournamentId, ConfigureWhiteLabelRequest request);

    /**
     * API 219: Get Live Broadcast Stream Overlay Configuration (OBS / vMix)
     */
    BroadcastOverlayConfigResponse getOverlayConfig(UserPrincipal currentUser, String matchId);

    /**
     * API 220: Get Embeddable Web Scorecard Widget Code
     */
    EmbedWidgetResponse getEmbedWidget(UserPrincipal currentUser, String tournamentId, String theme, String width);

    /**
     * API 221: Trigger Live Broadcast Event Graphic (Fours, Sixes, Wicket)
     */
    void triggerBroadcastGraphic(UserPrincipal currentUser, String matchId, TriggerGraphicRequest request);

    /**
     * API 222: Generate Comprehensive Match PDF Report
     */
    MatchPdfExportResponse exportMatchPdf(UserPrincipal currentUser, String matchId);

    /**
     * API 223: Generate Complete Tournament Summary PDF Booklet
     */
    TournamentBookletPdfResponse exportTournamentBookletPdf(UserPrincipal currentUser, String tournamentId);
}
