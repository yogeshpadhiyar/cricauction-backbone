package com.cricauction.modules.whitelabel.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfigureWhiteLabelRequest {
    @NotBlank(message = "App name is required")
    private String appName;

    @Builder.Default
    private String primaryColorHex = "#1E3A8A";

    @Builder.Default
    private String accentColorHex = "#F59E0B";

    private String customDomain;

    @Builder.Default
    private Boolean exclusiveSponsorOnly = true;
}
