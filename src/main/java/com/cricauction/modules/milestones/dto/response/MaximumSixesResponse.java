package com.cricauction.modules.milestones.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaximumSixesResponse {
    private Integer rank;
    private String playerId;
    private String name;
    private String team;
    private Integer sixes;
    private Double longestSixMeters;
}
