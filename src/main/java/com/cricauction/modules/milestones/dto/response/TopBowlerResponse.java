package com.cricauction.modules.milestones.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TopBowlerResponse {
    private Integer rank;
    private String playerId;
    private String name;
    private String team;
    private Integer wickets;
    private String overs;
    private Double economy;
    private String bestBowling;
    private Boolean isCapHolder;
}
