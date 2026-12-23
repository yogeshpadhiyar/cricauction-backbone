package com.cricauction.modules.sponsor.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadSponsorAssetsResponse {
    private String logoUrl;
    private String bannerUrl;
}
