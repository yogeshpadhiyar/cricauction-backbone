package com.cricauction.modules.marketplace.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketplaceListingDetailResponse {
    private String listingId;
    private String category;
    private String title;
    private String description;
    private String brand;
    private String condition;
    private BigDecimal price;
    private Boolean isNegotiable;
    private String city;
    private String state;
    private List<String> photos;
    private DetailSellerDto seller;
    private Integer viewsCount;
    private String status;
    private Instant postedAt;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DetailSellerDto {
        private String userId;
        private String name;
        private String photo;
        private String city;
        private long listingsCount;
    }
}
