package com.cricauction.modules.highlights.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentHighlightsResponse {
    private String tournamentId;
    private String tournamentName;
    private List<TournamentHighlightItemDto> highlights;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TournamentHighlightItemDto {
        private String highlightId;
        private String type;
        private String title;
        private String shareCardUrl;
    }
}
