package com.cricauction.modules.social.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeedCommentResponse {
    private String commentId;
    private String text;
    private AuthorDto author;
    private Instant createdAt;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AuthorDto {
        private String userId;
        private String name;
        private String photo;
    }
}
