package com.cricauction.modules.sponsor.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateSponsorRequest {
    @NotBlank(message = "Brand name is required")
    private String brandName;

    @Builder.Default
    private String tier = "TITLE_SPONSOR";

    private String websiteUrl;

    private List<String> placementSlots;
}
