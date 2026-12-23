package com.cricauction.modules.highlights.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShareHighlightResponse {
    private String shareUrl;
    private String shareText;
    private String shareCardUrl;
}
