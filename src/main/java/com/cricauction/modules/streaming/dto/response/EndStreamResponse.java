package com.cricauction.modules.streaming.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EndStreamResponse {
    private String streamId;
    private String status;
    private Integer totalViewers;
    private Integer peakViewers;
    private String duration;
}
