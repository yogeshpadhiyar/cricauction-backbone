package com.cricauction.modules.analytics.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WormResponse {
    private List<ProgressionPoint> progression;
    private List<WicketPoint> team1Wickets;
    private List<WicketPoint> team2Wickets;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProgressionPoint {
        private Double over;
        private Integer team1Runs;
        private Integer team2Runs;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WicketPoint {
        private Double over;
        private Integer score;
    }
}
