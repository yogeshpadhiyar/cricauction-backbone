package com.cricauction.modules.whitelabel.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchPdfExportResponse {
    private String pdfDownloadUrl;
    private Instant generatedAt;
}
