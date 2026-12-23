package com.cricauction.modules.classifieds.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassifiedsResponsesListResponse {
    private String postId;
    private List<ResponseItemDto> responses;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ResponseItemDto {
        private String responseId;
        private ResponderDto responder;
        private String message;
        private Instant respondedAt;
        private String status;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ResponderDto {
        private String userId;
        private String name;
        private String photo;
        private String playingRole;
        private String city;
    }
}
