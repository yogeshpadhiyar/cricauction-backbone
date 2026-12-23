package com.cricauction.modules.marketplace.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketplaceItemResponse {
    private String listingId;
    private String category;
    private String title;
    private String condition;
    private BigDecimal price;
    private Boolean isNegotiable;
    private String city;
    private String thumbnail;
    private SellerDto seller;
    private Instant postedAt;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SellerDto {
        private String userId;
        private String name;
        private String photo;
    }
}
