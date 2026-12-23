package com.cricauction.modules.analytics.dto.response;

import lombok.*;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WagonWheelResponse {
    private String playerId;
    private String playerName;
    private Integer totalRunsLogged;
    private List<ShotEntry> shots;
    private Map<String, Integer> zoneDistribution;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ShotEntry {
        private Integer runs;
        private Double angle;
        private Double distance;
        private String zone;
        private Double over;
    }
}
