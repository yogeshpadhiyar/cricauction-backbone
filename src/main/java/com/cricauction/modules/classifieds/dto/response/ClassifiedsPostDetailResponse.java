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
public class ClassifiedsPostDetailResponse {
    private String postId;
    private String type;
    private String title;
    private String description;
    private String city;
    private String state;
    private String format;
    private String playerRole;
    private String availability;
    private String contactPreference;
    private AuthorDto author;
    private String status;
    private Integer responsesCount;
    private Boolean isFeatured;
    private Instant postedAt;
    private LocalDate expiresAt;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AuthorDto {
        private String userId;
        private String name;
        private String photo;
        private String battingStyle;
        private String bowlingStyle;
        private Map<String, Object> careerStats;
    }
}
