package com.cricauction.modules.classifieds.dto.response;

import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassifiedsPostItemResponse {
    private String postId;
    private String type;
    private String title;
    private String description;
    private String city;
    private String format;
    private String playerRole;
    private String availability;
    private Double distanceKm;
    private AuthorItemDto author;
    private Integer responsesCount;
    private String status;
    private Boolean isFeatured;
    private Instant postedAt;
    private LocalDate expiresAt;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AuthorItemDto {
        private String userId;
        private String name;
        private String photo;
        private Map<String, Object> careerStats;
    }
}
