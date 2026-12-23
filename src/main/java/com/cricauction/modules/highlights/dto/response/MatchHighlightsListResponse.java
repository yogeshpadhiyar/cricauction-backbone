package com.cricauction.modules.highlights.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchHighlightsListResponse {
    private String matchId;
    private List<HighlightItemDto> highlights;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HighlightItemDto {
        private String highlightId;
        private String type;
        private String title;
        private String thumbnailUrl;
        private String shareCardUrl;
        private String shareLink;
        private Instant generatedAt;
    }
}
