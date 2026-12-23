package com.cricauction.modules.whitelabel.dto.response;

import lombok.*;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfigureWhiteLabelResponse {
    private String portalUrl;
    private Map<String, String> theme;
}
