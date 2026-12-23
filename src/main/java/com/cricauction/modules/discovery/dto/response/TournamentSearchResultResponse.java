package com.cricauction.modules.discovery.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentSearchResultResponse {
    private String tournamentId;
    private String name;
    private String location;
    private String format;
    private String startDate;
    private String status;
    private boolean registrationOpen;
    private Integer teamsCount;
    private Integer playersRegistered;
    private String bannerUrl;
}
