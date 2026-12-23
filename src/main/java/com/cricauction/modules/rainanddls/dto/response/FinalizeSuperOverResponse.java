package com.cricauction.modules.rainanddls.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinalizeSuperOverResponse {
    private String winnerTeamId;
    private String result;
}
