package com.cricauction.modules.tournamentformat.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AutoGenerateFixturesRequest {
    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    @NotNull(message = "Matches per day is required")
    @Min(value = 1, message = "Matches per day must be at least 1")
    private Integer matchesPerDay;

    private List<String> matchTimings;
    private List<String> grounds;

    @Builder.Default
    private Boolean interGroupMatches = false;
}
