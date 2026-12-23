package com.cricauction.modules.rainanddls.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordSuperOverDeliveryResponse {
    private Integer ball;
    private String superOverScore;
    private Integer targetForTeam2;
}
