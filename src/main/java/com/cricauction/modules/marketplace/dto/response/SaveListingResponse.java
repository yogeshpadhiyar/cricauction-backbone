package com.cricauction.modules.marketplace.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SaveListingResponse {
    private String listingId;
    private boolean isSaved;
}
