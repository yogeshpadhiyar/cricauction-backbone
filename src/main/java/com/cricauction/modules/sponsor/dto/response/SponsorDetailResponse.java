package com.cricauction.modules.sponsor.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SponsorDetailResponse {
    private String sponsorId;
    private String brandName;
    private String tier;
    private String websiteUrl;
    private String logoUrl;
    private String bannerUrl;
    private List<String> placementSlots;
}
