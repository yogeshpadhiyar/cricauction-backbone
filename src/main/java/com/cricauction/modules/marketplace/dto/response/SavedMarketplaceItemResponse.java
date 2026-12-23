package com.cricauction.modules.marketplace.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SavedMarketplaceItemResponse {
    private String listingId;
    private String title;
    private BigDecimal price;
    private String condition;
    private String thumbnail;
    private String status;
}
