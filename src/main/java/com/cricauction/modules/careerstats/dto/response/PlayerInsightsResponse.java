package com.cricauction.modules.careerstats.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerInsightsResponse {
    private String userId;
    private String period;
    private FormSummaryDto formSummary;
    private Map<String, Integer> scoringZones;
    private Map<String, Integer> dismissalPattern;
    private List<Map<String, Object>> runRateProgression;
    private BigDecimal powerplayAvg;
    private BigDecimal deathOversAvg;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FormSummaryDto {
        private String trend;
        private BigDecimal recentAverage;
        private BigDecimal careerAverage;
        private String formIndicator;
    }
}
