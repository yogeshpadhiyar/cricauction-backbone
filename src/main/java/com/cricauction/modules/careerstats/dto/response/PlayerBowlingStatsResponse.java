package com.cricauction.modules.careerstats.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerBowlingStatsResponse {
    private String userId;
    private String playerName;
    private String format;
    private String period;
    private BowlingStatsDto bowlingStats;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BowlingStatsDto {
        private Integer matches;
        private Integer innings;
        private BigDecimal overs;
        private Integer maidens;
        private Integer runs;
        private Integer wickets;
        private String bestInnings;
        private BigDecimal average;
        private BigDecimal economy;
        private BigDecimal strikeRate;
        private Integer fourWicketHauls;
        private Integer fiveWicketHauls;
        private Integer widesBowled;
        private Integer noballs;
    }
}
