package com.cricauction.modules.analytics.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaceOffResponse {
    private String batsmanName;
    private String bowlerName;
    private Integer ballsFaced;
    private Integer runsScored;
    private Integer timesDismissed;
    private Double strikeRate;
    private Integer dots;
    private Integer fours;
    private Integer sixes;
}
