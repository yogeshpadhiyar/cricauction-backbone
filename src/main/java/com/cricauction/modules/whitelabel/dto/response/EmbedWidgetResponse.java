package com.cricauction.modules.whitelabel.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmbedWidgetResponse {
    private String iframeHtml;
    private String scriptTag;
}
