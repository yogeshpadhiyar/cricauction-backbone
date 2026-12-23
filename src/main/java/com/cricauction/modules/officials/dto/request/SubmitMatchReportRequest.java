package com.cricauction.modules.officials.dto.request;

import com.cricauction.modules.officials.dto.FairPlayScoreDto;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitMatchReportRequest {
    @NotBlank(message = "Pitch rating is required (POOR, AVERAGE, GOOD, EXCELLENT)")
    private String pitchRating;

    @NotBlank(message = "Outfield rating is required (POOR, AVERAGE, GOOD, EXCELLENT)")
    private String outfieldRating;

    private List<FairPlayScoreDto> fairPlayScores;

    private List<String> disciplinaryIncidents;
}
