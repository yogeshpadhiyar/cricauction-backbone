package com.cricauction.modules.scoring.service;

import com.cricauction.modules.scoring.dto.request.*;
import com.cricauction.modules.scoring.dto.response.*;
import com.cricauction.security.UserPrincipal;

public interface ScoringService {

    /**
     * API 156: Record Granular Delivery (Ball Entry)
     */
    RecordDeliveryResponse recordDelivery(UserPrincipal currentUser, String matchId, RecordDeliveryRequest request);

    /**
     * API 157: Record Wicket Delivery
     */
    RecordWicketResponse recordWicket(UserPrincipal currentUser, String matchId, RecordWicketRequest request);

    /**
     * API 158: Undo Last Delivery
     */
    UndoDeliveryResponse undoDelivery(UserPrincipal currentUser, String matchId);

    /**
     * API 159: Edit Historical Delivery in Over
     */
    void editDelivery(UserPrincipal currentUser, String matchId, String deliveryId, EditHistoricalDeliveryRequest request);

    /**
     * API 160: Complete Over & Select Next Bowler
     */
    CompleteOverResponse completeOver(UserPrincipal currentUser, String matchId, CompleteOverRequest request);

    /**
     * API 161: Retire Batsman (Hurt / Out)
     */
    RetireBatsmanResponse retireBatsman(UserPrincipal currentUser, String matchId, RetireBatsmanRequest request);

    /**
     * API 162: Add Commentator Delivery Note
     */
    void addCommentary(UserPrincipal currentUser, String matchId, String deliveryId, AddCommentaryNoteRequest request);

    /**
     * API 163: Conclude Innings
     */
    ConcludeInningsResponse concludeInnings(UserPrincipal currentUser, String matchId, Integer inningsNumber, ConcludeInningsRequest request);

    /**
     * API 164: End Match & Declare Winner
     */
    FinalizeMatchResponse finalizeMatch(UserPrincipal currentUser, String matchId, FinalizeMatchRequest request);

    /**
     * API 165: Live Match State Snapshot (Full Sync)
     */
    LiveMatchStateResponse getLiveMatchState(UserPrincipal currentUser, String matchId);
}
