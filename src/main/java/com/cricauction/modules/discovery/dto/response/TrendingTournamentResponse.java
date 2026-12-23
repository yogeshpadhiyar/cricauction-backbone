package com.cricauction.modules.discovery.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrendingTournamentResponse {
    private String tournamentId;
    private String name;
    private String format;
    private String status;
    private boolean registrationOpen;
    private Integer trendScore;
    private Integer recentRegistrations;
}
