package com.cricauction.modules.marketplace.dto.request;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadMarketplacePhotosRequest {
    private List<String> photoUrls;
}
