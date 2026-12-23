package com.cricauction.modules.matchsetup.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddGuestPlayerRequest {
    @NotBlank(message = "Full name is required")
    private String fullName;

    private String mobile;

    @Builder.Default
    private String playingRole = "All-Rounder";

    private String battingStyle;

    private String bowlingStyle;
}
