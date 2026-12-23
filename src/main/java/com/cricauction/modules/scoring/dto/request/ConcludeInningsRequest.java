package com.cricauction.modules.scoring.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConcludeInningsRequest {
    @NotBlank(message = "Reason is required (ALL_OUT, OVERS_COMPLETED, DECLARED)")
    private String reason;
}
