package com.cricauction.modules.sponsor.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordSponsorAnalyticsRequest {
    @NotBlank(message = "Event type is required (IMPRESSION, CLICK)")
    private String eventType;

    @NotBlank(message = "Placement is required (SCORECARD_HEADER, STREAM_OVERLAY, etc.)")
    private String placement;

    private String matchId;
}
