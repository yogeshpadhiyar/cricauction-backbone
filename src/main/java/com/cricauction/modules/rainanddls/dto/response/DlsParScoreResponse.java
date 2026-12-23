package com.cricauction.modules.rainanddls.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DlsParScoreResponse {
    private Double currentOver;
    private Integer currentScore;
    private Integer wicketsDown;
    private Integer parScore;
    private String status;
}
