package com.cricauction.modules.rainanddls.service;

import com.cricauction.modules.rainanddls.dto.request.*;
import com.cricauction.modules.rainanddls.dto.response.*;
import com.cricauction.security.UserPrincipal;

public interface RainAndDlsService {

    /**
     * API 166: Log Weather Interruption (Rain Delay)
     */
    LogInterruptionResponse logInterruption(UserPrincipal currentUser, String matchId, LogInterruptionRequest request);

    /**
     * API 167: Apply DLS Target Recalculation
     */
    DlsCalculationResponse applyDlsRecalculation(UserPrincipal currentUser, String matchId, ApplyDlsRecalculationRequest request);

    /**
     * API 168: Get Live DLS Par Score Table
     */
    DlsParScoreResponse getDlsParScore(UserPrincipal currentUser, String matchId);

    /**
     * API 169: Initiate Super Over (Tied Match)
     */
    InitiateSuperOverResponse initiateSuperOver(UserPrincipal currentUser, String matchId, InitiateSuperOverRequest request);

    /**
     * API 170: Record Super Over Delivery
     */
    RecordSuperOverDeliveryResponse recordSuperOverDelivery(UserPrincipal currentUser, String matchId, RecordSuperOverDeliveryRequest request);

    /**
     * API 171: Conclude Super Over & Set Match Outcome
     */
    FinalizeSuperOverResponse finalizeSuperOver(UserPrincipal currentUser, String matchId);
}
