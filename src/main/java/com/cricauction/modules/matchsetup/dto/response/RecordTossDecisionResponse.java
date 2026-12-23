package com.cricauction.modules.matchsetup.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordTossDecisionResponse {
    private String matchId;
    private String tossSummary;
    private String pitchCondition;
    private String weatherCondition;
}
