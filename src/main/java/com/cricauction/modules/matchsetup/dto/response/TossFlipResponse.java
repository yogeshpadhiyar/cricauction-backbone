package com.cricauction.modules.matchsetup.dto.response;

import lombok.*;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TossFlipResponse {
    private String matchId;
    private String calledByTeamId;
    private String call;
    private String tossOutcome;
    private String winnerTeamId;
    private String winnerTeamName;
    private Instant timestamp;
}
