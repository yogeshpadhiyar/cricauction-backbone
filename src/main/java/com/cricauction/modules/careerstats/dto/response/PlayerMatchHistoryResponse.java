package com.cricauction.modules.careerstats.dto.response;

import lombok.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerMatchHistoryResponse {
    private List<MatchHistoryItemDto> items;
    private PaginationDto pagination;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MatchHistoryItemDto {
        private String matchId;
        private String tournamentName;
        private LocalDate date;
        private String team;
        private String opponent;
        private Map<String, Object> batting;
        private Map<String, Object> bowling;
        private Integer mvpPoints;
        private String result;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PaginationDto {
        private int page;
        private int limit;
        private long total;
        private boolean hasNext;
    }
}
