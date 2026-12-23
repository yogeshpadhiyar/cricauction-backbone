package com.cricauction.modules.scoring.dto.ws;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScoringWebSocketEvent {
    private String eventType; // MATCH_BALL_LOGGED, MATCH_WICKET_FALL, MATCH_OVER_END, MATCH_MILESTONE, MATCH_RESULT_DECLARED
    private String matchId;
    private Object payload;
    @Builder.Default
    private Instant timestamp = Instant.now();
}
