package com.cricauction.modules.whitelabel.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TriggerGraphicRequest {
    @NotBlank(message = "Graphic type is required (SIX_CELEBRATION, FOUR_CELEBRATION, WICKET_ALERT)")
    private String graphicType;

    private String sponsorLogoUrl;

    @Builder.Default
    private Integer durationSeconds = 5;
}
