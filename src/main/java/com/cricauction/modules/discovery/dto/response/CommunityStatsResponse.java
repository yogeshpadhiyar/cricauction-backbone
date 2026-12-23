package com.cricauction.modules.discovery.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommunityStatsResponse {
    private long totalPlayers;
    private long totalTournaments;
    private long totalMatches;
    private long totalTeams;
    private int activeCities;
    private int activeStates;
}
