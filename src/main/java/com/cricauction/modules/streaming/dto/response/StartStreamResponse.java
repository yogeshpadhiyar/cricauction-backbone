package com.cricauction.modules.streaming.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StartStreamResponse {
    private String streamId;
    private String matchId;
    private String streamKey;
    private String rtmpUrl;

    @JsonProperty("hls_url")
    private String hlsUrl;

    private String viewerUrl;
    private String status;
}
