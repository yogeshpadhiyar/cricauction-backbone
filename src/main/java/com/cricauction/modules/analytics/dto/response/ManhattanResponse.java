package com.cricauction.modules.analytics.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ManhattanResponse {
    private TeamOverStats team1;
    private TeamOverStats team2;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TeamOverStats {
        private String teamId;
        private List<OverRunEntry> overs;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OverRunEntry {
        private Integer over;
        private Integer runs;
        private Integer wickets;
    }
}
