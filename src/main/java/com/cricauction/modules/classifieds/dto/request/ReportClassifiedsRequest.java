package com.cricauction.modules.classifieds.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportClassifiedsRequest {
    @NotBlank(message = "Reason is required")
    private String reason;
    private String description;
}
