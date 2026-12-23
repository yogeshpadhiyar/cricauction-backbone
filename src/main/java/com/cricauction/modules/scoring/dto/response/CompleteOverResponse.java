package com.cricauction.modules.scoring.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompleteOverResponse {
    private Integer completedOver;
    private Boolean maidenOver;
    private Integer runsInOver;
    private String newStriker;
    private String newNonStriker;
    private IncomingBowlerSummary incomingBowler;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class IncomingBowlerSummary {
        private String id;
        private String name;
        private Integer oversRemaining;
    }
}
