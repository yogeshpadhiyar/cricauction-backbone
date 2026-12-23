package com.cricauction.modules.whitelabel.dto.response;

import lombok.*;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BroadcastOverlayConfigResponse {
    private Map<String, String> browserSourceUrls;
    private Integer refreshIntervalMs;
}
