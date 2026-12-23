package com.cricauction.modules.matchsetup.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TriggerTossRequest {
    @NotBlank(message = "Calling team ID is required")
    private String callingTeamId;

    @NotBlank(message = "Toss call (HEADS or TAILS) is required")
    private String call;
}
