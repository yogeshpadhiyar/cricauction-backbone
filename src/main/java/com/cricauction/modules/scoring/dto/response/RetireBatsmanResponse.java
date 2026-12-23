package com.cricauction.modules.scoring.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RetireBatsmanResponse {
    private String retiredPlayerId;
    private Boolean canResumeLater;
    private String activeStrikerId;
}
