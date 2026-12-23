package com.cricauction.modules.marketplace.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarkSoldResponse {
    private String listingId;
    private String status;
}
