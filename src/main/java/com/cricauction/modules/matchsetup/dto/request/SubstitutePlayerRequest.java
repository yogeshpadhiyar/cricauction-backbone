package com.cricauction.modules.matchsetup.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubstitutePlayerRequest {
    @NotBlank(message = "Team ID is required")
    private String teamId;

    @NotBlank(message = "Outgoing player ID is required")
    private String outgoingPlayerId;

    @NotBlank(message = "Incoming player ID is required")
    private String incomingPlayerId;

    @NotBlank(message = "Reason is required")
    private String reason;

    @NotNull(message = "Over number is required")
    @Min(value = 0, message = "Over number cannot be negative")
    private Integer overNumber;
}
