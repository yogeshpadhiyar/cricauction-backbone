package com.cricauction.modules.ground.dto.response;

import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroundReviewItemResponse {
    private String reviewId;
    private Integer rating;
    private String review;
    private ReviewAuthorDto author;
    private LocalDate playedAt;
    private Instant createdAt;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ReviewAuthorDto {
        private String userId;
        private String name;
        private String photo;
    }
}
