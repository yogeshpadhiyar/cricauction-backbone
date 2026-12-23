package com.cricauction.modules.discovery.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamSearchResultResponse {
    private String teamId;
    private String teamName;
    private String logo;
    private String city;
    private String captainName;
    private Integer tournamentsPlayed;
    private Integer tournamentsWon;
}
