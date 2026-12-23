package com.cricauction.modules.marketplace.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportMarketplaceListingRequest {

    @NotBlank(message = "Reason is required")
    private String reason;

    private String description;
}
