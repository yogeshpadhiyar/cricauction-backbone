package com.cricauction.modules.highlights.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GenerateHighlightJobResponse {
    private String jobId;
    private String matchId;
    private String status;
}
