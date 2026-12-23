package com.cricauction.modules.streaming.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StreamDetailResponse {
    private String streamId;
    private String status;
    private String title;

    @JsonProperty("hls_url")
    private String hlsUrl;

    private Integer viewerCount;
    private Instant startedAt;
}
