package com.cricauction.modules.careerstats.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerFieldingStatsResponse {
    private String userId;
    private String playerName;
    private FieldingStatsDto fieldingStats;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FieldingStatsDto {
        private Integer catches;
        private Integer runOuts;
        private Integer stumpings;
        private Integer directHits;
        private Integer droppedCatches;
    }
}
