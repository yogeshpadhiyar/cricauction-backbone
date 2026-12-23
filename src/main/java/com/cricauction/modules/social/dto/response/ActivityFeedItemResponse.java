package com.cricauction.modules.social.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityFeedItemResponse {
    private String feedId;
    private String type;
    private ActorDto actor;
    private Map<String, Object> content;
    private Integer cheersCount;
    private Integer commentsCount;
    private Boolean hasUserCheered;
    private Instant createdAt;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ActorDto {
        private String userId;
        private String name;
        private String photo;
    }
}
