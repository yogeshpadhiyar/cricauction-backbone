package com.cricauction.modules.streaming.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StreamVodResponse {
    private String streamId;
    private String vodUrl;
    private String duration;
    private Instant endedAt;
}
