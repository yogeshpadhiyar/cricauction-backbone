package com.cricauction.modules.scoring.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UndoDeliveryResponse {
    private RestoredScore restoredScore;
    private String activeStrikerId;
    private String activeBowlerId;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RestoredScore {
        private Integer runs;
        private Integer wickets;
        private String overs;
    }
}
