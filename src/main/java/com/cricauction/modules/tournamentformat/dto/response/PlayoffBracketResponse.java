package com.cricauction.modules.tournamentformat.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayoffBracketResponse {
    private PlayoffSlot qualifier1;
    private PlayoffSlot eliminator;
    private PlayoffSlot qualifier2;
    private PlayoffSlot finalMatch;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PlayoffSlot {
        private String matchId;
        private String team1;
        private String team2;
        private String winnerMovesTo;
        private String loserMovesTo;
    }
}
