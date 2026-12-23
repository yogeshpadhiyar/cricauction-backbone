package com.cricauction.modules.sponsor.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SponsorRoiReportResponse {
    private String sponsorId;
    private String brandName;
    private Long totalImpressions;
    private Long totalClicks;
    private Long uniqueUsersReached;
    private String topPlacement;
}
