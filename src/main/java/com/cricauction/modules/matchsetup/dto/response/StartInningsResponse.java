package com.cricauction.modules.matchsetup.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StartInningsResponse {
    private Integer inningsNumber;
    private InningsPlayerSummary striker;
    private InningsPlayerSummary nonStriker;
    private InningsPlayerSummary bowler;
}
