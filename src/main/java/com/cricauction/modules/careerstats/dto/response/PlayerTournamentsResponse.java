package com.cricauction.modules.careerstats.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerTournamentsResponse {
    private List<TournamentParticipationDto> items;
    private PaginationDto pagination;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TournamentParticipationDto {
        private String tournamentId;
        private String name;
        private String format;
        private String team;
        private Long soldPrice;
        private String status;
        private Integer matchesPlayed;
        private Integer runs;
        private Integer wickets;
        private Integer mvpPoints;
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
