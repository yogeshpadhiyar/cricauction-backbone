package com.cricauction.modules.streaming.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StreamItemResponse {
    private String streamId;
    private String title;
    private String status;
    private Integer viewerCount;
    private String thumbnailUrl;
    private String matchId;
    private Instant startedAt;
}
