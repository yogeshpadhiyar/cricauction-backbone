package com.cricauction.modules.marketplace.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateMarketplaceListingResponse {
    private String listingId;
    private String category;
    private String status;
}
