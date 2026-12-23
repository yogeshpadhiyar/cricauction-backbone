package com.cricauction.modules.matchsetup.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitLineupRequest {
    @NotBlank(message = "Captain player ID is required")
    private String captainPlayerId;

    private String viceCaptainPlayerId;

    private String wicketKeeperPlayerId;

    @NotEmpty(message = "Playing XI player list cannot be empty")
    private List<String> playingXiPlayerIds;

    private List<String> substitutePlayerIds;

    private List<String> impactPlayerNominees;
}
