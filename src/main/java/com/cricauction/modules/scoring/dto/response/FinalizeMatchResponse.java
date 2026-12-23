package com.cricauction.modules.scoring.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinalizeMatchResponse {
    private String matchId;
    private String status;
    private String result;
    private String playerOfTheMatch;
}
