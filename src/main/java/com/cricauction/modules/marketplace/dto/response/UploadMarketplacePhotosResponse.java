package com.cricauction.modules.marketplace.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadMarketplacePhotosResponse {
    private List<String> uploadedUrls;
}
