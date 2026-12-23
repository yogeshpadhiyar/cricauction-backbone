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
public class PlayerBattingStatsResponse {
    private String userId;
    private String playerName;
    private String format;
    private String period;
    private BattingStatsDto battingStats;
    private List<Integer> formLast5Innings;
    private Integer mvpPoints;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BattingStatsDto {
        private Integer matches;
        private Integer innings;
        private Integer notOuts;
        private Integer runs;
        private Integer highestScore;
        private BigDecimal average;
        private BigDecimal strikeRate;
        private Integer hundreds;
        private Integer fifties;
        private Integer thirties;
        private Integer fours;
        private Integer sixes;
        private Integer ducks;
        private Map<String, Integer> dismissalTypes;
    }
}
