package com.cricauction.modules.scoring.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordWicketResponse {
    private String deliveryId;
    private FallOfWicketSummary fallOfWicket;
    private String newBatsmanAtCrease;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FallOfWicketSummary {
        private Integer wicketNumber;
        private Integer teamScore;
        private String overs;
        private String dismissedPlayer;
        private String howOut;
    }
}
