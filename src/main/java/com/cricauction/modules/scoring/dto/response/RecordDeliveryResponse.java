package com.cricauction.modules.scoring.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordDeliveryResponse {
    private String deliveryId;
    private InningsScoreSummary inningsScore;
    private StrikerSummary striker;
    private BowlerSummary bowler;
    private Boolean nextFreeHit;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class InningsScoreSummary {
        private Integer runs;
        private Integer wickets;
        private String overs;
        private Double crr;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StrikerSummary {
        private String id;
        private Integer runs;
        private Integer balls;
        private Integer fours;
        private Integer sixes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BowlerSummary {
        private String id;
        private String overs;
        private Integer maidens;
        private Integer runs;
        private Integer wickets;
    }
}
