package com.cricauction.modules.marketplace.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MyMarketplaceItemResponse {
    private String listingId;
    private String title;
    private BigDecimal price;
    private String status;
    private Integer viewsCount;
    private Instant postedAt;
}
