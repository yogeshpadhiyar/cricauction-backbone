package com.cricauction.modules.matchsetup.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubstitutePlayerResponse {
    private String replacedPlayerId;
    private String activePlayerId;
    private Integer overNumber;
}
