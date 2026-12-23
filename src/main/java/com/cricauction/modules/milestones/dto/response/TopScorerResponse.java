package com.cricauction.modules.milestones.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TopScorerResponse {
    private Integer rank;
    private String playerId;
    private String name;
    private String team;
    private Integer runs;
    private Integer innings;
    private Double average;
    private Double strikeRate;
    private Integer fifties;
    private Integer centuries;
    private Boolean isCapHolder;
}
